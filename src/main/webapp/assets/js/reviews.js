(function () {
    'use strict';

    var starLabels = {
        1: '1/5 - Rất tệ',
        2: '2/5 - Không hài lòng',
        3: '3/5 - Bình thường',
        4: '4/5 - Hài lòng',
        5: '5/5 - Rất hài lòng'
    };

    var picker = document.getElementById('starRatingPicker');
    if (picker) {
        var radios = picker.querySelectorAll('input[name="rating"]');
        var buttons = picker.querySelectorAll('.star-picker-btn');
        var labelEl = document.getElementById('starRatingText');

        function getSelectedRating() {
            for (var i = 0; i < radios.length; i++) {
                if (radios[i].checked) {
                    return parseInt(radios[i].value, 10) || 5;
                }
            }
            return 5;
        }

        function renderStars(value) {
            for (var i = 0; i < buttons.length; i++) {
                var btnVal = parseInt(buttons[i].getAttribute('data-value'), 10);
                if (btnVal <= value) {
                    buttons[i].classList.add('is-filled');
                } else {
                    buttons[i].classList.remove('is-filled');
                }
            }
            if (labelEl) {
                labelEl.textContent = starLabels[value] || (value + '/5');
            }
        }

        for (var j = 0; j < buttons.length; j++) {
            buttons[j].addEventListener('mouseenter', function () {
                var hoverVal = parseInt(this.getAttribute('data-value'), 10);
                if (hoverVal) {
                    renderStars(hoverVal);
                }
            });
            buttons[j].addEventListener('click', function () {
                var val = parseInt(this.getAttribute('data-value'), 10);
                var radio = picker.querySelector('input[name="rating"][value="' + val + '"]');
                if (radio) {
                    radio.checked = true;
                }
                renderStars(val);
            });
        }

        picker.addEventListener('mouseleave', function () {
            renderStars(getSelectedRating());
        });

        for (var k = 0; k < radios.length; k++) {
            radios[k].addEventListener('change', function () {
                renderStars(getSelectedRating());
            });
        }

        renderStars(getSelectedRating());
    }

    var commentArea = document.getElementById('reviewCommentInput');
    var counterEl = document.getElementById('reviewCharCount');
    if (commentArea && counterEl) {
        var syncCounter = function () {
            counterEl.textContent = commentArea.value.length + ' / 500';
        };
        commentArea.addEventListener('input', syncCounter);
        syncCounter();
    }

    var deleteForms = document.querySelectorAll('.js-confirm-action-form');
    for (var d = 0; d < deleteForms.length; d++) {
        deleteForms[d].addEventListener('submit', function (event) {
            var msg = this.getAttribute('data-confirm-msg') || 'Bạn có chắc chắn muốn thực hiện thao tác này?';
            if (!window.confirm(msg)) {
                event.preventDefault();
            }
        });
    }
})();
