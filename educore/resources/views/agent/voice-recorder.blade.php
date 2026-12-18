<div class="voice-actions">
    <button type="button" id="voice-discard" hidden>Discard recording</button>
    <small id="voice-status" role="status"></small>
</div>
<audio id="voice-preview" controls hidden aria-label="Preview your voice note"></audio>

@push('scripts')
<script>
(() => {
    const record = document.getElementById('voice-record');
    const form = record.form;
    const status = document.getElementById('voice-status');
    const discard = document.getElementById('voice-discard');
    const preview = document.getElementById('voice-preview');
    const attachment = form.elements.attachment;
    const send = form.querySelector('[type=submit]');
    const fileName = document.getElementById('chat-file-name');
    const clear = document.getElementById('chat-file-clear');
    function selectedFile() {
        const file = attachment.files[0];
        fileName.textContent = file?.name || '';
        clear.hidden = !file;
        record.disabled = Boolean(file);
    }
    attachment.addEventListener('change', selectedFile);
    clear.addEventListener('click', () => {
        attachment.value = '';
        selectedFile();
        attachment.focus();
    });
    function recording(active) {
        const label = active ? 'Stop recording' : 'Record voice note';
        record.setAttribute('aria-label', label);
        record.title = label;
        record.classList.toggle('recording', active);
    }
    const formats = [['audio/webm;codecs=opus', 'webm'], ['audio/mp4', 'm4a'], ['audio/ogg;codecs=opus', 'ogg']];
    const format = formats.find(([type]) => window.MediaRecorder?.isTypeSupported?.(type));
    if (!format || !navigator.mediaDevices?.getUserMedia || !window.FormDataEvent) {
        record.hidden = false;
        record.title = 'Attach a voice recording';
        record.setAttribute('aria-label', record.title);
        record.addEventListener('click', () => {
            const accept = attachment.accept;
            attachment.accept = '.webm,.ogg,.m4a';
            attachment.click();
            attachment.accept = accept;
        });
        return;
    }

    record.hidden = false;
    let recorder, stream, clip, timer, previewUrl;
    function releaseMic() {
        clearTimeout(timer);
        stream?.getTracks().forEach(track => track.stop());
        stream = null;
    }
    function reset() {
        releaseMic();
        if (previewUrl) URL.revokeObjectURL(previewUrl);
        previewUrl = null;
        clip = null;
        preview.removeAttribute('src');
        preview.load();
        preview.hidden = discard.hidden = true;
        record.hidden = record.disabled = attachment.disabled = send.disabled = false;
        recording(false);
        status.textContent = '';
    }
    discard.addEventListener('click', reset);
    form.addEventListener('formdata', event => {
        if (clip) event.formData.set('attachment', clip, 'Voice note.' + format[1]);
    });
    record.addEventListener('click', async () => {
        if (recorder?.state === 'recording') {
            record.disabled = true;
            recorder.stop();
            return;
        }
        record.disabled = send.disabled = attachment.disabled = true;
        status.textContent = 'Waiting for microphone…';
        try {
            stream = await navigator.mediaDevices.getUserMedia({audio:true});
            recorder = new MediaRecorder(stream, {mimeType:format[0], audioBitsPerSecond:64000});
            const parts = [];
            recorder.ondataavailable = event => { if (event.data.size) parts.push(event.data); };
            recorder.onerror = () => {
                recorder.onstop = null;
                reset();
                status.textContent = 'Recording interrupted. Please try again.';
            };
            recorder.onstop = () => {
                releaseMic();
                clip = new Blob(parts, {type:format[0]});
                if (!clip.size || clip.size > 10 * 1024 * 1024) {
                    reset();
                    status.textContent = 'Recording is empty or too large. Please record again.';
                    return;
                }
                previewUrl = URL.createObjectURL(clip);
                preview.src = previewUrl;
                preview.hidden = discard.hidden = send.disabled = false;
                record.hidden = true;
                status.textContent = 'Voice note ready to send.';
            };
            recorder.start();
            recording(true);
            record.disabled = false;
            status.textContent = 'Recording · up to 3 minutes';
            timer = setTimeout(() => { if (recorder.state === 'recording') recorder.stop(); }, 180000);
        } catch {
            reset();
            status.textContent = 'Microphone unavailable. Allow microphone access or attach an audio recording.';
        }
    });
    window.addEventListener('pagehide', () => {
        if (recorder) recorder.onstop = null;
        reset();
    });
})();
</script>
@endpush
