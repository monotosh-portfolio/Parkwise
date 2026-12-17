// Confirm dialogs for destructive or state-changing actions
document.querySelectorAll('form[data-confirm]').forEach(form => {
  form.addEventListener('submit', e => {
    if (!confirm(form.dataset.confirm)) {
      e.preventDefault();
    }
  });
});

// Live client-side table/card filtering
document.querySelectorAll('[data-filter]').forEach(input => {
  input.addEventListener('input', () => {
    const query = input.value.trim().toLowerCase();
    const targetSelector = input.dataset.filter;
    const rows = document.querySelectorAll(targetSelector + ' tbody tr, ' + targetSelector + ' .filter-item');
    let visibleCount = 0;

    rows.forEach(row => {
      const match = row.textContent.toLowerCase().includes(query);
      row.hidden = !match;
      if (match) visibleCount++;
    });

    const emptyNotice = document.querySelector(input.dataset.empty || (targetSelector + '-empty'));
    if (emptyNotice) {
      emptyNotice.hidden = visibleCount > 0 || rows.length === 0;
    }
  });
});

// Smart Vehicle Type -> Available Slot picker
(function initBookingPicker() {
  const typeSelect = document.getElementById('type');
  const slotSelect = document.getElementById('slot');
  if (!typeSelect || !slotSelect) return;

  const allSlotOptions = [...slotSelect.querySelectorAll('option[data-type]')];
  const preselectedId = slotSelect.dataset.preselected || '';

  const renderMatchingSlots = () => {
    const matching = allSlotOptions.filter(opt => opt.dataset.type === typeSelect.value);
    if (matching.length === 0) {
      const emptyOpt = document.createElement('option');
      emptyOpt.value = '';
      emptyOpt.textContent = 'No available ' + typeSelect.value + ' slots right now';
      emptyOpt.disabled = true;
      emptyOpt.selected = true;
      slotSelect.replaceChildren(emptyOpt);
      return;
    }
    slotSelect.replaceChildren(...matching);
    const preferred = matching.find(o => o.value === preselectedId);
    if (preferred) {
      preferred.selected = true;
    } else {
      matching[0].selected = true;
    }
  };

  if (preselectedId) {
    const preOption = allSlotOptions.find(o => o.value === preselectedId);
    if (preOption && preOption.dataset.type) {
      typeSelect.value = preOption.dataset.type;
    }
  }

  typeSelect.addEventListener('change', renderMatchingSlots);
  renderMatchingSlots();

  // Saved Vehicle quick-fill dropdown (optional on dashboard)
  const savedSelect = document.getElementById('savedVehicleSelect');
  const numberInput = document.getElementById('number');
  const modelInput = document.getElementById('modelName');
  if (savedSelect && numberInput) {
    savedSelect.addEventListener('change', () => {
      const selected = savedSelect.options[savedSelect.selectedIndex];
      if (!selected || !selected.value) return;
      numberInput.value = selected.dataset.number || '';
      if (modelInput) {
        modelInput.value = selected.dataset.model || '';
      }
      if (selected.dataset.type) {
        typeSelect.value = selected.dataset.type;
        renderMatchingSlots();
      }
    });
  }
})();

// Clicking an available slot card selects it in the booking form
document.querySelectorAll('[data-pick-slot]').forEach(btn => {
  btn.addEventListener('click', () => {
    const typeSelect = document.getElementById('type');
    const slotSelect = document.getElementById('slot');
    if (!typeSelect || !slotSelect) return;

    typeSelect.value = btn.dataset.slotType;
    typeSelect.dispatchEvent(new Event('change'));
    slotSelect.value = btn.dataset.pickSlot;
    document.getElementById('bookingFormSection')?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    document.getElementById('number')?.focus();
  });
});

// Interactive Parking Fee Calculator Widget
(function initFeeCalculator() {
  const calcType = document.getElementById('calcType');
  const calcMinutes = document.getElementById('calcMinutes');
  const calcMinutesLabel = document.getElementById('calcMinutesLabel');
  const calcTotal = document.getElementById('calcTotal');
  const calcBreakdown = document.getElementById('calcBreakdown');
  if (!calcType || !calcMinutes || !calcTotal) return;

  const rates = { BIKE: 10, CAR: 20, SUV: 30 };

  const updateCalc = () => {
    const minutes = Math.max(15, parseInt(calcMinutes.value || '60', 10));
    const rate = rates[calcType.value] || 20;
    const billedHours = Math.max(1, Math.ceil(minutes / 60));
    const total = billedHours * rate;

    const hrs = Math.floor(minutes / 60);
    const mins = minutes % 60;
    if (calcMinutesLabel) {
      calcMinutesLabel.textContent = (hrs > 0 ? hrs + 'h ' : '') + (mins > 0 ? mins + 'm' : '') + ` (${minutes} min)`;
    }
    calcTotal.textContent = '₹' + total;
    if (calcBreakdown) {
      calcBreakdown.textContent = `${billedHours} started hr${billedHours > 1 ? 's' : ''} × ₹${rate}/hr`;
    }
  };

  calcType.addEventListener('change', updateCalc);
  calcMinutes.addEventListener('input', updateCalc);
  updateCalc();
})();

// Password visibility toggle
document.querySelectorAll('[data-toggle-password]').forEach(btn => {
  btn.addEventListener('click', () => {
    const input = document.getElementById(btn.dataset.togglePassword);
    if (!input) return;
    const isPassword = input.type === 'password';
    input.type = isPassword ? 'text' : 'password';
    const icon = btn.querySelector('i');
    if (icon) {
      icon.className = isPassword ? 'bi bi-eye-slash' : 'bi bi-eye';
    }
  });
});

// Demo quick-fill helper on Login page
document.querySelectorAll('[data-demo-email]').forEach(btn => {
  btn.addEventListener('click', () => {
    const emailInput = document.getElementById('loginEmail');
    const passInput = document.getElementById('loginPassword');
    if (emailInput && passInput) {
      emailInput.value = btn.dataset.demoEmail;
      passInput.value = btn.dataset.demoPass;
      emailInput.focus();
    }
  });
});

// Download CSV report from table
document.querySelectorAll('[data-report]').forEach(btn => {
  btn.addEventListener('click', () => {
    const tableSelector = btn.dataset.report || '#history';
    const table = document.querySelector(tableSelector);
    if (!table) return;
    const rows = [...table.querySelectorAll('tr')].filter(r => !r.hidden);
    const csv = rows.map(r =>
      [...r.cells].slice(0, -1).map(c =>
        '"' + c.innerText.trim().replace(/\s+/g, ' ').replace(/"/g, '""') + '"'
      ).join(',')
    ).join('\n');

    const a = document.createElement('a');
    a.href = URL.createObjectURL(new Blob(['\ufeff' + csv], { type: 'text/csv;charset=utf-8;' }));
    a.download = 'parkwise-report.csv';
    a.click();
  });
});

// Print triggers
document.querySelectorAll('[data-print]').forEach(btn => {
  btn.addEventListener('click', () => window.print());
});
