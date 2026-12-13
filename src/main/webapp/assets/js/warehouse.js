(function () {
    'use strict';

    var toggles = document.querySelectorAll('.sidebar-toggle[aria-controls]');
    for (var s = 0; s < toggles.length; s++) {
        toggles[s].addEventListener('click', function () {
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

    // Chuyển tab Lịch sử nhập kho / xuất kho / kiểm kê
    var tabButtons = document.querySelectorAll('.wh-tab-btn');
    var tabPanels = document.querySelectorAll('.wh-tab-panel');
    function activateTab(tabName) {
        for (var i = 0; i < tabButtons.length; i++) {
            var isMatch = tabButtons[i].getAttribute('data-tab') === tabName;
            tabButtons[i].classList.toggle('is-active', isMatch);
            tabButtons[i].setAttribute('aria-selected', isMatch ? 'true' : 'false');
        }
        for (var j = 0; j < tabPanels.length; j++) {
            var panelMatch = tabPanels[j].getAttribute('data-panel') === tabName;
            tabPanels[j].hidden = !panelMatch;
        }
    }
    for (var t = 0; t < tabButtons.length; t++) {
        tabButtons[t].addEventListener('click', function () {
            activateTab(this.getAttribute('data-tab'));
        });
    }

    // Mở nhanh form kiểm kê cho 1 sản phẩm cụ thể
    var auditCard = document.getElementById('stockAuditCard');
    var auditProductId = document.getElementById('auditProductId');
    var auditProductName = document.getElementById('auditProductName');
    var auditSystemQty = document.getElementById('auditSystemQty');
    var auditActualInput = document.getElementById('auditActualQuantity');
    var auditNoteInput = document.getElementById('auditNoteInput');
    var auditOpenBtns = document.querySelectorAll('.js-open-audit-btn');
    var auditCancelBtn = document.getElementById('cancelAuditBtn');

    for (var a = 0; a < auditOpenBtns.length; a++) {
        auditOpenBtns[a].addEventListener('click', function () {
            var pid = this.getAttribute('data-product-id') || '';
            var pname = this.getAttribute('data-product-name') || '';
            var sysQty = this.getAttribute('data-system-qty') || '0';
            if (auditProductId) auditProductId.value = pid;
            if (auditProductName) auditProductName.textContent = '#' + pid + ' — ' + pname;
            if (auditSystemQty) auditSystemQty.textContent = sysQty;
            if (auditActualInput) auditActualInput.value = sysQty;
            if (auditNoteInput) auditNoteInput.value = '';
            if (auditCard) {
                auditCard.hidden = false;
                auditCard.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            }
            if (auditActualInput) auditActualInput.focus();
        });
    }

    if (auditCancelBtn && auditCard) {
        auditCancelBtn.addEventListener('click', function () {
            auditCard.hidden = true;
        });
    }

    // Nếu vừa audit thành công (?message=audited), tự chuyển sang tab Lịch sử kiểm kê
    if (window.location.search.indexOf('message=audited') !== -1) {
        activateTab('audits');
    }
})();
