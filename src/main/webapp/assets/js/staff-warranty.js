(function () {
    'use strict';

    var toggles = document.querySelectorAll('.sidebar-toggle[aria-controls]');
    for (var t = 0; t < toggles.length; t++) {
        toggles[t].addEventListener('click', function () {
            var targetId = this.getAttribute('aria-controls');
            var panel = targetId ? document.getElementById(targetId) : null;
            if (panel) {
                var isOpen = panel.classList.toggle('is-open');
                this.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
            }
        });
    }

    var serverErrorAlert = document.getElementById('serverErrorAlert');
    if (serverErrorAlert) {
        serverErrorAlert.focus();
    }

    var sharedNoteInput = document.getElementById('sharedResolutionNote');
    var noteSyncForms = document.querySelectorAll('.js-sync-note-form');
    for (var s = 0; s < noteSyncForms.length; s++) {
        noteSyncForms[s].addEventListener('submit', function (event) {
            if (sharedNoteInput) {
                var hidden = this.querySelector('input[name="resolutionNote"]');
                if (hidden) {
                    hidden.value = sharedNoteInput.value.trim();
                }
            }
            var msg = this.getAttribute('data-confirm-msg');
            if (msg && !window.confirm(msg)) {
                event.preventDefault();
            }
        });
    }

    var confirmForms = document.querySelectorAll('.js-confirm-status-form');
    for (var i = 0; i < confirmForms.length; i++) {
        if (confirmForms[i].classList.contains('js-sync-note-form')) {
            continue;
        }
        confirmForms[i].addEventListener('submit', function (event) {
            var msg = this.getAttribute('data-confirm-msg') || 'Bạn có chắc chắn muốn thực hiện thao tác này?';
            if (!window.confirm(msg)) {
                event.preventDefault();
            }
        });
    }
    var fallbackImgs = document.querySelectorAll('img[data-fallback-src]');
    for (var f = 0; f < fallbackImgs.length; f++) {
        fallbackImgs[f].addEventListener('error', function () {
            var fallback = this.getAttribute('data-fallback-src');
            if (fallback && this.getAttribute('data-fallback-applied') !== '1') {
                this.setAttribute('data-fallback-applied', '1');
                this.src = fallback;
            }
        });
    }
})();
