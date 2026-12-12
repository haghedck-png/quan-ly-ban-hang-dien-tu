(function () {
    'use strict';

    var paymentRadios = document.querySelectorAll('input[name="paymentMethod"]');
    var bankGuide = document.getElementById('bankTransferGuide');

    function syncPaymentUI() {
        var selectedVal = 'COD';
        for (var i = 0; i < paymentRadios.length; i++) {
            var radio = paymentRadios[i];
            var card = radio.closest('.payment-option-card');
            if (radio.checked) {
                selectedVal = radio.value;
                if (card) {
                    card.classList.add('is-selected');
                }
            } else if (card) {
                card.classList.remove('is-selected');
            }
        }
        if (bankGuide) {
            var isBank = selectedVal === 'BANK_TRANSFER';
            bankGuide.hidden = !isBank;
            bankGuide.setAttribute('aria-hidden', isBank ? 'false' : 'true');
        }
    }

    if (paymentRadios.length > 0) {
        for (var r = 0; r < paymentRadios.length; r++) {
            paymentRadios[r].addEventListener('change', syncPaymentUI);
        }
        syncPaymentUI();
    }

    function copyTextFallback(text) {
        var ta = document.createElement('textarea');
        ta.value = text;
        ta.setAttribute('readonly', '');
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        try {
            document.execCommand('copy');
        } catch (err) {
            // noop
        }
        document.body.removeChild(ta);
    }

    var copyButtons = document.querySelectorAll('.js-copy-transfer');
    for (var c = 0; c < copyButtons.length; c++) {
        copyButtons[c].addEventListener('click', function () {
            var btn = this;
            var textToCopy = btn.getAttribute('data-copy-text') || '';
            if (!textToCopy) {
                return;
            }
            var labelEl = btn.querySelector('.js-copy-label') || btn;
            var defaultLabel = btn.getAttribute('data-default-label') || labelEl.textContent.trim();
            if (!btn.getAttribute('data-default-label')) {
                btn.setAttribute('data-default-label', defaultLabel);
            }
            var statusId = btn.getAttribute('data-status-target');
            var statusEl = statusId ? document.getElementById(statusId) : null;

            function markCopied() {
                labelEl.textContent = '\u2713 Đã sao chép';
                btn.classList.add('is-copied');
                if (statusEl) {
                    statusEl.textContent = 'Đã sao chép "' + textToCopy + '" vào bộ nhớ tạm.';
                }
                if (btn._copyTimer) {
                    window.clearTimeout(btn._copyTimer);
                }
                btn._copyTimer = window.setTimeout(function () {
                    labelEl.textContent = defaultLabel;
                    btn.classList.remove('is-copied');
                }, 2000);
            }

            if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
                navigator.clipboard.writeText(textToCopy).then(markCopied).catch(function () {
                    copyTextFallback(textToCopy);
                    markCopied();
                });
            } else {
                copyTextFallback(textToCopy);
                markCopied();
            }
        });
    }

    var fallbackImgs = document.querySelectorAll('img[data-fallback-src]');
    for (var f = 0; f < fallbackImgs.length; f++) {
        fallbackImgs[f].addEventListener('error', function () {
            var fallback = this.getAttribute('data-fallback-src');
            if (fallback && this.getAttribute('src') !== fallback) {
                this.removeAttribute('data-fallback-src');
                this.src = fallback;
            }
        });
    }

    var cancelForms = document.querySelectorAll('.js-cancel-order-form');
    for (var k = 0; k < cancelForms.length; k++) {
        if (!cancelForms[k].getAttribute('data-confirm-bound')) {
            cancelForms[k].setAttribute('data-confirm-bound', 'true');
            cancelForms[k].addEventListener('submit', function (event) {
                var orderId = this.getAttribute('data-order-id') || '';
                var ok = window.confirm('Bạn có chắc chắn muốn hủy đơn hàng #' + orderId + '? Tồn kho sản phẩm sẽ được hoàn lại.');
                if (!ok) {
                    event.preventDefault();
                }
            });
        }
    }

    var confirmPayForms = document.querySelectorAll('.js-confirm-payment-form');
    for (var p = 0; p < confirmPayForms.length; p++) {
        confirmPayForms[p].addEventListener('submit', function (event) {
            var orderId = this.getAttribute('data-order-id') || '';
            var amount = this.getAttribute('data-order-amount') || '';
            var msg = 'Xác nhận đã nhận đủ thanh toán'
                + (amount ? ' (' + amount + ')' : '')
                + ' cho đơn hàng #' + orderId + '? Trạng thái thanh toán sẽ chuyển sang ĐÃ THANH TOÁN (PAID).';
            if (!window.confirm(msg)) {
                event.preventDefault();
            }
        });
    }
})();
