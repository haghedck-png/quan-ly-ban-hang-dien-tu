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

    var budgetInput = document.getElementById('consultBudget');
    var presetBtns = document.querySelectorAll('.js-budget-preset[data-budget]');
    function syncActivePreset(val) {
        var digits = (val || '').replace(/\D/g, '');
        for (var i = 0; i < presetBtns.length; i++) {
            var isMatch = presetBtns[i].getAttribute('data-budget') === digits;
            presetBtns[i].classList.toggle('is-active', isMatch);
            presetBtns[i].setAttribute('aria-pressed', isMatch ? 'true' : 'false');
        }
    }
    if (budgetInput && presetBtns.length > 0) {
        syncActivePreset(budgetInput.value);
        budgetInput.addEventListener('input', function () {
            syncActivePreset(this.value);
        });
        for (var p = 0; p < presetBtns.length; p++) {
            presetBtns[p].addEventListener('click', function () {
                var formatted = this.getAttribute('data-formatted') || this.getAttribute('data-budget') || '';
                budgetInput.value = formatted;
                syncActivePreset(formatted);
                budgetInput.focus();
            });
        }
    }

    var insertBtns = document.querySelectorAll('.js-insert-part[data-target][data-select]');
    for (var b = 0; b < insertBtns.length; b++) {
        insertBtns[b].addEventListener('click', function () {
            var selectId = this.getAttribute('data-select');
            var targetId = this.getAttribute('data-target');
            var selectEl = selectId ? document.getElementById(selectId) : null;
            var textareaEl = targetId ? document.getElementById(targetId) : null;
            if (!selectEl || !textareaEl) {
                return;
            }
            var opt = selectEl.options[selectEl.selectedIndex];
            if (!opt || !opt.value) {
                selectEl.focus();
                return;
            }
            var name = opt.getAttribute('data-name') || '';
            var price = opt.getAttribute('data-price') || '';
            var line = '- ' + name + ' | ' + price + ' ₫';
            var current = textareaEl.value;
            if (current && !current.endsWith('\n')) {
                textareaEl.value = current + '\n' + line;
            } else {
                textareaEl.value = current + line;
            }
            textareaEl.focus();
            textareaEl.selectionStart = textareaEl.value.length;
            textareaEl.selectionEnd = textareaEl.value.length;
        });
    }

    var confirmForms = document.querySelectorAll('.js-confirm-form');
    for (var f = 0; f < confirmForms.length; f++) {
        confirmForms[f].addEventListener('submit', function (event) {
            var msg = this.getAttribute('data-confirm-msg') || 'Bạn có chắc chắn muốn thực hiện thao tác này?';
            if (!window.confirm(msg)) {
                event.preventDefault();
            }
        });
    }
})();
