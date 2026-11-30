(() => {
    const button = document.getElementById('bonde-resend');
    if (!button) {
        return;
    }

    const end = Date.now() + Number(button.dataset.wait) * 1000;
    let timer;

    const tick = () => {
        const seconds = Math.max(0, Math.ceil((end - Date.now()) / 1000));
        button.disabled = seconds > 0;
        button.textContent = seconds > 0
            ? button.dataset.waitingLabel + ' ' + Math.floor(seconds / 60) + ':' + String(seconds % 60).padStart(2, '0')
            : button.dataset.label;
        if (seconds === 0) {
            clearInterval(timer);
        }
    };

    timer = setInterval(tick, 500);
    tick();

    button.form.addEventListener('submit', () => {
        button.disabled = true;
    });
})();
