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
    const field = form.elements.body;
    const fileChoice = document.getElementById('chat-file-choice');
    const documentPicker = document.getElementById('chat-document');
    const draft = document.getElementById('chat-photo-draft');
    let draftUrl;
    let nextPickerType = 'image/*';
    attachment.addEventListener('click', () => {
        attachment.accept = nextPickerType;
        nextPickerType = 'image/*';
    });
    function pickOther(types) {
        if (attachment.disabled) return;
        nextPickerType = types;
        attachment.click();
    }
    documentPicker.addEventListener('click', () => pickOther('.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.webm,.ogg,.m4a'));
    let voiceReady = false;
    function syncAction() {
        const ready = Boolean(field.value.trim() || attachment.files.length || voiceReady);
        send.hidden = !ready || send.disabled;
        record.hidden = !send.hidden;
    }
    function resizeField() {
        field.style.height = '44px';
        field.style.height = Math.min(112, Math.max(44, field.scrollHeight + 2)) + 'px';
        syncAction();
    }
    field.addEventListener('input', resizeField);
    resizeField();
    function selectedFile() {
        const file = attachment.files[0];
        if (draftUrl) URL.revokeObjectURL(draftUrl);
        draftUrl = null;
        draft.removeAttribute('src');
        draft.hidden = true;
        if (file && ['image/jpeg','image/png','image/webp'].includes(file.type)) {
            draftUrl = URL.createObjectURL(file);
            draft.src = draftUrl;
            draft.hidden = false;
        }
        fileName.textContent = file?.name || '';
        fileChoice.hidden = !file;
        syncAction();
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
        syncAction();
        record.title = 'Attach a voice recording';
        record.setAttribute('aria-label', record.title);
        record.addEventListener('click', () => {
            pickOther('.webm,.ogg,.m4a');
        });
        return;
    }

    syncAction();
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
        record.hidden = record.disabled = documentPicker.disabled = attachment.disabled = send.disabled = false;
        voiceReady = false;
        syncAction();
        recording(false);
        status.textContent = '';
    }
    discard.addEventListener('click', reset);
    form.addEventListener('chat-reset', reset);
    form.addEventListener('formdata', event => {
        if (clip) event.formData.set('attachment', clip, 'Voice note.' + format[1]);
    });
    record.addEventListener('click', async () => {
        if (recorder?.state === 'recording') {
            record.disabled = true;
            recorder.stop();
            return;
        }
        record.disabled = send.disabled = documentPicker.disabled = attachment.disabled = true;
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
                voiceReady = true;
                syncAction();
                status.textContent = 'Voice note ready to send.';
            };
            recorder.start();
            recording(true);
            record.disabled = false;
            status.textContent = 'Recording · up to 3 minutes';
            timer = setTimeout(() => { if (recorder.state === 'recording') recorder.stop(); }, 180000);
        } catch (error) {
            reset();
            const notices = {
                NotAllowedError: 'Microphone access was denied. Open this site’s browser permissions, allow Microphone, then tap the mic again. If blocked, check the browser’s microphone permission in your phone settings.',
                NotFoundError: 'No microphone was found. Connect one or attach an audio file with +.',
                NotReadableError: 'The microphone is busy. Close the other recording app and try again.'
            };
            status.textContent = notices[error.name] || 'Recording could not start. Try again or attach an audio file with +.';
        }
    });
    window.addEventListener('pagehide', () => {
        if (recorder) recorder.onstop = null;
        reset();
    });
})();
</script>
@endpush
