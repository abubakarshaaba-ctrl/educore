<div class="voice-actions">
    <button type="button" id="voice-record" hidden>Record voice note</button>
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
    const formats = [['audio/webm;codecs=opus', 'webm'], ['audio/mp4', 'm4a'], ['audio/ogg;codecs=opus', 'ogg']];
    const format = formats.find(([type]) => window.MediaRecorder?.isTypeSupported?.(type));
    if (!format || !navigator.mediaDevices?.getUserMedia || !window.FormDataEvent) {
        status.textContent = 'To send a voice note, attach a WebM, M4A or Ogg recording.';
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
        record.textContent = 'Record voice note';
        status.textContent = '';
    }
    attachment.addEventListener('change', () => { record.disabled = attachment.files.length > 0; });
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
            record.textContent = 'Stop recording';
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
