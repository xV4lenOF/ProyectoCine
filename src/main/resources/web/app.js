let SNACKS = [];
let PRICING = { adulto: 22, nino: 13, mayor: 16, d0: 0, d1: 0, d2: 0 };
let catalog = { disponibles: [], proximamente: [] };
let heroIdx = 0;
let heroTimer = null;
let currentMovie = null;
let selectedDayIdx = 0;
let selectedDayLabel = 'HOY';
let selectedTime = '';
let selectedSeats = new Set();
let tickets = { adulto: 0, nino: 0, mayor: 0 };
let snackCart = {};
let publicSnackCat = 'PALOMITAS';
let wizSnackCat = 'PALOMITAS';
let adminToken = null;

function getRealDays() {
  const fmt = new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'long' });
  return [0, 1, 2].map(offset => {
    const d = new Date();
    d.setDate(d.getDate() + offset);
    return fmt.format(d).replace(' de ', ' ').toUpperCase();
  });
}

document.querySelectorAll('.nav-btn').forEach(btn => {
  btn.addEventListener('click', () => switchPublicView(btn.dataset.view));
});

function switchPublicView(viewName) {
  document.querySelectorAll('.nav-btn').forEach(b => b.classList.toggle('active', b.dataset.view === viewName));
  document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
  document.getElementById('view-' + viewName).classList.add('active');
}

async function loadInitialData() {
  const [mRes, sRes, pRes] = await Promise.all([
    fetch('/api/movies'), fetch('/api/snacks'), fetch('/api/pricing')
  ]);
  catalog = await mRes.json();
  SNACKS = await sRes.json();
  PRICING = await pRes.json();

  if (catalog.disponibles.length > 0) {
    document.getElementById('hero-banner').classList.remove('hidden');
    renderHero(0);
    startHeroRotation();
  }
  document.getElementById('movies-grid').innerHTML = renderCards(catalog.disponibles, false);
  document.getElementById('upcoming-grid').innerHTML = renderCards(catalog.proximamente, true);
  renderDulceriaCatalog();
  if (adminToken) renderAdminCatalogLists();
}

function renderHero(idx) {
  const list = catalog.disponibles;
  if (!list.length) return;
  heroIdx = (idx + list.length) % list.length;
  const hero = list[heroIdx];
  document.getElementById('hero-bg').style.backgroundImage = `url('${hero.imagen}')`;
  document.getElementById('hero-poster').src = hero.imagen;
  document.getElementById('hero-title').textContent = hero.titulo;
  document.getElementById('hero-meta').textContent = `${hero.duracion} · ${hero.clasificacion}`;
  document.getElementById('hero-sinopsis').textContent = hero.sinopsis;
  document.getElementById('hero-buy-btn').onclick = () => openWizard(hero.id);
  document.getElementById('hero-dots').innerHTML = list.map((_, i) =>
    `<span class="hero-dot ${i === heroIdx ? 'active' : ''}" onclick="renderHero(${i})"></span>`
  ).join('');
}
window.renderHero = renderHero;

function startHeroRotation() {
  if (heroTimer) clearInterval(heroTimer);
  heroTimer = setInterval(() => renderHero(heroIdx + 1), 5000);
}
document.getElementById('hero-prev').onclick = () => { renderHero(heroIdx - 1); startHeroRotation(); };
document.getElementById('hero-next').onclick = () => { renderHero(heroIdx + 1); startHeroRotation(); };

function renderCards(list, isUpcoming) {
  return list.map(m => `
    <div class="movie-card">
      <img src="${m.imagen}" alt="${m.titulo}" />
      <div class="info">
        <div>
          ${isUpcoming ? '<span class="pill-gold" style="margin-bottom:6px">PREVENTA</span>' : ''}
          <h3>${m.titulo}</h3>
          <p class="muted">${m.duracion} · ${m.clasificacion}</p>
        </div>
        <button class="btn btn-primary" onclick="openWizard(${m.id})">
          ${isUpcoming ? '🎟️ Reservar Preventa' : '🎟️ Comprar Entradas'}
        </button>
      </div>
    </div>
  `).join('');
}

document.querySelectorAll('#public-snack-tabs .snack-tab').forEach(btn => {
  btn.onclick = () => {
    publicSnackCat = btn.dataset.cat;
    document.querySelectorAll('#public-snack-tabs .snack-tab').forEach(b => b.classList.toggle('active', b === btn));
    renderDulceriaCatalog();
  };
});

document.querySelectorAll('#wiz-snack-tabs .snack-tab').forEach(btn => {
  btn.onclick = () => {
    wizSnackCat = btn.dataset.cat;
    document.querySelectorAll('#wiz-snack-tabs .snack-tab').forEach(b => b.classList.toggle('active', b === btn));
    renderWizardSnacks();
  };
});

function renderDulceriaCatalog() {
  const list = SNACKS.filter(s => s.cat === publicSnackCat);
  document.getElementById('dulceria-catalog').innerHTML = list.map(s => `
    <div class="snack-card">
      <img src="${s.img}" alt="${s.name}" />
      <strong>${s.name}</strong>
      <span class="snack-price">S/ ${Number(s.price).toFixed(2)}</span>
      <span class="muted">Disponible al comprar tus entradas</span>
    </div>
  `).join('');
}

window.openWizard = function(movieId) {
  currentMovie = [...catalog.disponibles, ...catalog.proximamente].find(m => m.id === movieId);
  if (!currentMovie) return;

  selectedSeats.clear();
  tickets = { adulto: 0, nino: 0, mayor: 0 };
  snackCart = {};
  selectedDayIdx = 0;
  document.getElementById('checkout-msg').textContent = '';

  const roomNum = ((currentMovie.id - 1) % 3) + 1;
  document.getElementById('wiz-badge').textContent = currentMovie.proximamente ? 'PREVENTA EXCLUSIVA' : 'EN CARTELERA';
  document.getElementById('wiz-title').textContent = currentMovie.titulo;
  document.getElementById('wiz-subtitle').textContent = `${currentMovie.duracion} · ${currentMovie.clasificacion}`;
  document.getElementById('wiz-poster').src = currentMovie.imagen;
  document.getElementById('wiz-sinopsis').textContent = currentMovie.sinopsis;
  document.getElementById('wiz-room').value = `SALA 0${roomNum}`;

  renderDayPills();
  renderWizardTimes();
  renderWizardSnacks();
  document.getElementById('booking-wizard').classList.remove('hidden');

  if (currentMovie.proximamente) runVirtualQueue();
  else {
    document.getElementById('virtual-queue').classList.add('hidden');
    goStep(1);
  }
};

function renderDayPills() {
  const dayBox = document.getElementById('wiz-day-pills');
  const lbl = document.getElementById('lbl-wiz-days');
  if (currentMovie.proximamente) {
    lbl.classList.add('hidden');
    dayBox.innerHTML = '';
    selectedDayLabel = 'PREVENTA';
    return;
  }
  lbl.classList.remove('hidden');
  const days = getRealDays();
  selectedDayLabel = days[selectedDayIdx] || days[0];
  dayBox.innerHTML = days.map((d, i) => {
    const disc = [PRICING.d0, PRICING.d1, PRICING.d2][i] || 0;
    return `<button type="button" class="time-pill ${i === selectedDayIdx ? 'active' : ''}" onclick="selectDay(${i}, '${d}', this)">${d}${disc > 0 ? ` (-${disc}%)` : ''}</button>`;
  }).join('');
}

window.selectDay = function(idx, label, el) {
  selectedDayIdx = idx;
  selectedDayLabel = label;
  document.querySelectorAll('#wiz-day-pills .time-pill').forEach(p => p.classList.remove('active'));
  el.classList.add('active');
  renderWizardTimes();
};

function runVirtualQueue() {
  document.querySelectorAll('.step-pane').forEach(p => p.classList.remove('active'));
  const qBox = document.getElementById('virtual-queue');
  const bar = document.getElementById('queue-progress');
  const st = document.getElementById('queue-status');
  qBox.classList.remove('hidden');
  bar.style.width = '10%';
  st.textContent = 'Turno asignado en fila virtual...';
  setTimeout(() => { bar.style.width = '55%'; st.textContent = 'Verificando disponibilidad de preventa...'; }, 400);
  setTimeout(() => { bar.style.width = '100%'; st.textContent = '¡Es tu turno!'; }, 850);
  setTimeout(() => { qBox.classList.add('hidden'); goStep(1); }, 1150);
}

document.getElementById('wiz-close').onclick = () => document.getElementById('booking-wizard').classList.add('hidden');

function renderWizardTimes() {
  let times = currentMovie.proximamente
    ? (currentMovie.horarios || []).flat()
    : ((currentMovie.horarios && currentMovie.horarios[selectedDayIdx]) || ['04:00 PM']);
  selectedTime = times[0] || '04:00 PM';
  document.getElementById('wiz-times').innerHTML = times.map((t, i) =>
    `<button type="button" class="time-pill ${i === 0 ? 'active' : ''}" onclick="selectTime(this, '${t}')">${t}</button>`
  ).join('');
}

window.selectTime = function(el, t) {
  selectedTime = t;
  document.querySelectorAll('#wiz-times .time-pill').forEach(p => p.classList.remove('active'));
  el.classList.add('active');
};

window.goStep = function(n) {
  document.querySelectorAll('.step').forEach(s => s.classList.toggle('active', Number(s.dataset.step) === n));
  document.querySelectorAll('.step-pane').forEach(p => p.classList.remove('active'));
  document.getElementById('step-' + n).classList.add('active');
  if (n === 2) loadSeatMap();
  if (n === 3) syncTicketCounts();
  if (n === 5) renderSummary();
};

document.getElementById('btn-to-step2').onclick = () => goStep(2);
document.getElementById('btn-to-step3').onclick = () => {
  if (selectedSeats.size === 0) return alert('Selecciona al menos una butaca.');
  goStep(3);
};
document.getElementById('btn-to-step4').onclick = () => {
  const totalT = tickets.adulto + tickets.nino + tickets.mayor;
  if (totalT !== selectedSeats.size) return alert(`Debes asignar exactamente ${selectedSeats.size} entradas (tienes ${totalT}).`);
  goStep(4);
};
document.getElementById('btn-to-step5').onclick = () => goStep(5);

async function loadSeatMap() {
  selectedSeats.clear();
  document.getElementById('lbl-seats').textContent = 'Ninguno';
  const room = `SALA 0${((currentMovie.id - 1) % 3) + 1}`;
  const res = await fetch(`/api/seats?movieId=${currentMovie.id}&date=${encodeURIComponent(selectedDayLabel)}&time=${encodeURIComponent(selectedTime)}&room=${encodeURIComponent(room)}`);
  const data = await res.json();
  const occupied = new Set(data.occupied || []);

  const map = document.getElementById('seat-map');
  map.innerHTML = '';
  for (const r of ['A', 'B', 'C', 'D', 'E', 'F']) {
    for (let c = 1; c <= 10; c++) {
      const code = r + c;
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.textContent = code;
      btn.className = 'seat' + (occupied.has(code) ? ' occupied' : '');
      btn.disabled = occupied.has(code);
      btn.onclick = () => {
        if (selectedSeats.has(code)) { selectedSeats.delete(code); btn.classList.remove('selected'); }
        else { selectedSeats.add(code); btn.classList.add('selected'); }
        document.getElementById('lbl-seats').textContent = selectedSeats.size ? Array.from(selectedSeats).join(', ') : 'Ninguno';
      };
      map.appendChild(btn);
    }
  }
}

function getEffectivePrices() {
  const disc = currentMovie.proximamente ? 0 : ([PRICING.d0, PRICING.d1, PRICING.d2][selectedDayIdx] || 0);
  const f = (100 - disc) / 100;
  return {
    disc,
    adulto: Math.round(PRICING.adulto * f * 100) / 100,
    nino: Math.round(PRICING.nino * f * 100) / 100,
    mayor: Math.round(PRICING.mayor * f * 100) / 100
  };
}

function syncTicketCounts() {
  document.getElementById('lbl-seat-count').textContent = selectedSeats.size;
  const eff = getEffectivePrices();
  const badge = document.getElementById('lbl-discount-badge');
  if (eff.disc > 0) {
    badge.classList.remove('hidden');
    badge.textContent = `${eff.disc}% DESCUENTO APLICADO`;
  } else {
    badge.classList.add('hidden');
  }
  document.getElementById('lbl-price-adulto').textContent = `General 2D · S/ ${eff.adulto.toFixed(2)}`;
  document.getElementById('lbl-price-nino').textContent = `Tarifa Infantil · S/ ${eff.nino.toFixed(2)}`;
  document.getElementById('lbl-price-mayor').textContent = `Tarifa Preferencial · S/ ${eff.mayor.toFixed(2)}`;

  if (tickets.adulto + tickets.nino + tickets.mayor !== selectedSeats.size) {
    tickets = { adulto: selectedSeats.size, nino: 0, mayor: 0 };
  }
  document.getElementById('qty-adulto').textContent = tickets.adulto;
  document.getElementById('qty-nino').textContent = tickets.nino;
  document.getElementById('qty-mayor').textContent = tickets.mayor;
}

window.chgTicket = function(type, delta) {
  const next = tickets[type] + delta;
  const sum = tickets.adulto + tickets.nino + tickets.mayor + delta;
  if (next < 0 || sum > selectedSeats.size) return;
  tickets[type] = next;
  document.getElementById('qty-' + type).textContent = next;
};

function renderWizardSnacks() {
  const list = SNACKS.filter(s => s.cat === wizSnackCat);
  document.getElementById('wiz-snacks').innerHTML = list.map(s => `
    <div class="snack-card">
      <img src="${s.img}" alt="${s.name}" />
      <strong style="font-size:13px">${s.name}</strong>
      <span class="snack-price">S/ ${Number(s.price).toFixed(2)}</span>
      <div class="qty-ctrl">
        <button type="button" onclick="chgSnack('${s.code}', -1)">-</button>
        <span id="snk-${s.code}">${snackCart[s.code] || 0}</span>
        <button type="button" onclick="chgSnack('${s.code}', 1)">+</button>
      </div>
    </div>
  `).join('');
}

window.chgSnack = function(code, delta) {
  const cur = snackCart[code] || 0;
  const next = Math.max(0, cur + delta);
  snackCart[code] = next;
  const el = document.getElementById('snk-' + code);
  if (el) el.textContent = next;
};

document.getElementById('pay-method').addEventListener('change', (e) => {
  document.getElementById('yape-qr-box').classList.toggle('hidden', e.target.value !== 'Yape');
});

function renderSummary() {
  const eff = getEffectivePrices();
  const lines = [];
  let total = 0;
  if (tickets.adulto > 0) { const s = tickets.adulto * eff.adulto; total += s; lines.push([`${tickets.adulto}x Entrada Adulto`, s]); }
  if (tickets.nino > 0) { const s = tickets.nino * eff.nino; total += s; lines.push([`${tickets.nino}x Entrada Niño`, s]); }
  if (tickets.mayor > 0) { const s = tickets.mayor * eff.mayor; total += s; lines.push([`${tickets.mayor}x Entrada Adulto Mayor`, s]); }
  for (const s of SNACKS) {
    const q = snackCart[s.code] || 0;
    if (q > 0) { const sub = q * s.price; total += sub; lines.push([`${q}x ${s.name}`, sub]); }
  }
  document.getElementById('summary-lines').innerHTML = `
    <div class="summary-line-row"><span>Película</span><strong>${currentMovie.titulo}</strong></div>
    <div class="summary-line-row"><span>Función</span><span>${selectedDayLabel} · ${selectedTime}</span></div>
    <div class="summary-line-row"><span>Butacas</span><span>${Array.from(selectedSeats).join(', ')}</span></div>
    ${lines.map(([l, v]) => `<div class="summary-line-row"><span>${l}</span><span>S/ ${v.toFixed(2)}</span></div>`).join('')}
  `;
  document.getElementById('summary-total-amount').textContent = `S/ ${total.toFixed(2)}`;
}

document.getElementById('checkout-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('checkout-msg');
  const tipoDoc = document.getElementById('tipo-doc').value;
  const doc = document.getElementById('doc-num').value.trim();
  const nombre = document.getElementById('cli-name').value.trim();
  const email = document.getElementById('cli-email').value.trim();
  const phone = document.getElementById('cli-phone').value.trim();

  if (tipoDoc === 'DNI' && !/^\d{8}$/.test(doc)) {
    msg.className = 'msg err'; msg.textContent = '❌ El DNI debe tener exactamente 8 dígitos.'; return;
  }
  if (tipoDoc === 'RUC' && !/^\d{11}$/.test(doc)) {
    msg.className = 'msg err'; msg.textContent = '❌ El RUC debe tener exactamente 11 dígitos.'; return;
  }
  if (!/^[A-Za-zÁÉÍÓÚáéíóúÑñ ]{3,}$/.test(nombre)) {
    msg.className = 'msg err'; msg.textContent = '❌ Ingresa un nombre completo válido (solo letras).'; return;
  }
  if (!/^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(email)) {
    msg.className = 'msg err'; msg.textContent = '❌ Correo inválido. Usa formato ejemplo@dominio.com'; return;
  }
  if (!/^\d{9}$/.test(phone)) {
    msg.className = 'msg err'; msg.textContent = '❌ El teléfono debe tener exactamente 9 dígitos.'; return;
  }

  msg.className = 'msg';
  msg.textContent = 'Procesando compra en MySQL...';

  const snacksCsv = Object.entries(snackCart).filter(([, q]) => q > 0).map(([c, q]) => `${c}:${q}`).join(',');
  const res = await fetch('/api/sales', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      movieId: String(currentMovie.id),
      dayIdx: String(selectedDayIdx),
      fecha: selectedDayLabel,
      hora: selectedTime,
      asientos: Array.from(selectedSeats).join(','),
      adultos: String(tickets.adulto),
      ninos: String(tickets.nino),
      mayores: String(tickets.mayor),
      snacks: snacksCsv,
      tipoDocumento: tipoDoc,
      documento: doc,
      nombre, email,
      telefono: phone,
      metodoPago: document.getElementById('pay-method').value
    })
  });
  const data = await res.json();
  if (res.ok) {
    msg.className = 'msg ok';
    msg.textContent = `✅ ¡Compra Exitosa! Venta: ${data.ventaId} | Ticket: ${data.ticketId} | Total: S/ ${Number(data.total).toFixed(2)}`;
  } else {
    msg.className = 'msg err';
    msg.textContent = '❌ ' + (data.error || 'No se pudo completar la compra.');
  }
});

// === LOGIN Y CONSOLA PRIVADA DE ADMINISTRADOR ===
document.getElementById('btn-open-login').onclick = () => document.getElementById('login-modal').classList.remove('hidden');
document.getElementById('btn-close-login').onclick = () => document.getElementById('login-modal').classList.add('hidden');
document.getElementById('btn-back-client').onclick = () => switchPublicView('cartelera');
document.getElementById('btn-toggle-admin-view').onclick = () => openAdminWorkspace();

document.getElementById('btn-logout').onclick = () => {
  adminToken = null;
  document.getElementById('admin-badge').classList.add('hidden');
  document.getElementById('btn-open-login').classList.remove('hidden');
  switchPublicView('cartelera');
};

document.getElementById('admin-login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('adm-login-msg');
  const res = await fetch('/api/admin/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      username: document.getElementById('adm-user').value,
      password: document.getElementById('adm-pass').value
    })
  });
  const data = await res.json();
  if (res.ok) {
    adminToken = data.token;
    document.getElementById('login-modal').classList.add('hidden');
    document.getElementById('btn-open-login').classList.add('hidden');
    document.getElementById('admin-badge').classList.remove('hidden');
    document.getElementById('admin-user-label').textContent = '● ' + data.user;
    openAdminWorkspace();
  } else {
    msg.className = 'msg err';
    msg.textContent = data.error || 'Credenciales inválidas.';
  }
});

function openAdminWorkspace() {
  document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
  document.getElementById('view-admin').classList.add('active');
  loadAdminData();
  loadMonitoring();
  renderAdminCatalogLists();
  loadPricingToForm();
}

document.querySelectorAll('.subtab').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.subtab').forEach(b => b.classList.remove('active'));
    document.querySelectorAll('.subpane').forEach(p => p.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById('sub-' + btn.dataset.sub).classList.add('active');
  });
});

function renderBarChart(containerId, items) {
  const el = document.getElementById(containerId);
  if (!items || items.length === 0) {
    el.innerHTML = '<span class="muted">Sin datos registrados aún.</span>';
    return;
  }
  const max = Math.max(...items.map(i => Number(i.value) || 0), 1);
  el.innerHTML = items.map(i => {
    const pct = Math.round(((Number(i.value) || 0) * 100) / max);
    return `
      <div class="bar-row">
        <div class="bar-row-head"><span>${i.name} (${i.count})</span><strong>S/ ${Number(i.value).toFixed(2)}</strong></div>
        <div class="bar-track"><div class="bar-fill" style="width:${pct}%"></div></div>
      </div>
    `;
  }).join('');
}

async function loadAdminData() {
  if (!adminToken) return;
  const headers = { 'Authorization': 'Bearer ' + adminToken };
  const dashRes = await fetch('/api/admin/dashboard', { headers });
  if (dashRes.ok) {
    const d = await dashRes.json();
    document.getElementById('kpi-count').textContent = d.salesCount;
    document.getElementById('kpi-rev').textContent = 'S/ ' + Number(d.totalRevenue).toFixed(2);
    document.getElementById('kpi-avg').textContent = 'S/ ' + Number(d.averageTicket).toFixed(2);
    document.getElementById('kpi-cust').textContent = d.uniqueCustomers;
    renderBarChart('chart-movies', d.topMovies);
    renderBarChart('chart-payments', d.paymentTotals);
  }
  const q = encodeURIComponent(document.getElementById('adm-search').value || '');
  const salesRes = await fetch('/api/admin/sales?q=' + q, { headers });
  if (salesRes.ok) {
    const list = await salesRes.json();
    document.getElementById('adm-sales-body').innerHTML = list.map(s => `
      <tr>
        <td>${s.id}</td><td>${s.date}</td><td>${s.customer}</td>
        <td>${s.movie}</td><td>${s.seats}</td><td>${s.payment}</td>
        <td>S/ ${Number(s.total).toFixed(2)}</td><td>${s.state}</td>
        <td style="white-space:nowrap">
          <button class="btn btn-outline btn-sm" onclick="viewSaleDetail('${s.id}')">👁️ Ver</button>
          <button class="btn btn-primary btn-sm" onclick="deleteSale('${s.id}')">🗑️</button>
        </td>
      </tr>
    `).join('');
  }
}

document.getElementById('btn-adm-search').onclick = loadAdminData;
document.getElementById('btn-export-xlsx').onclick = async () => {
  const res = await fetch('/api/admin/export/xlsx', { headers: { 'Authorization': 'Bearer ' + adminToken } });
  if (!res.ok) return alert('Error al exportar Excel');
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'reporte_ventas_cinee.xlsx';
  a.click();
  URL.revokeObjectURL(url);
};

document.getElementById('btn-close-sd').onclick = () => document.getElementById('sale-detail-modal').classList.add('hidden');

window.viewSaleDetail = async (id) => {
  const res = await fetch('/api/admin/sales/detail?id=' + encodeURIComponent(id), {
    headers: { 'Authorization': 'Bearer ' + adminToken }
  });
  if (!res.ok) return alert('No se pudo cargar el detalle.');
  const d = await res.json();
  document.getElementById('sd-title').textContent = 'Detalle de Venta · ' + d.id;
  document.getElementById('sd-body').innerHTML = `
    <div class="summary-line-row"><span>Fecha</span><span>${d.date}</span></div>
    <div class="summary-line-row"><span>Cliente</span><strong>${d.customer} (${d.doc})</strong></div>
    <div class="summary-line-row"><span>Correo / Teléfono</span><span>${d.email || '—'} · ${d.phone || '—'}</span></div>
    <div class="summary-line-row"><span>Película</span><strong>${d.movie}</strong></div>
    <div class="summary-line-row"><span>Función / Sala</span><span>${d.fnDate} ${d.fnTime} · ${d.room}</span></div>
    <div class="summary-line-row"><span>Asientos</span><span>${d.seats}</span></div>
    <div class="summary-line-row"><span>Pago / Ticket</span><span>${d.payment} · ${d.ticket}</span></div>
    <hr style="border-color:var(--border);width:100%">
    ${d.lines.map(l => `<div class="summary-line-row"><span>${l.qty}x ${l.name} (${l.cat})</span><span>S/ ${Number(l.sub).toFixed(2)}</span></div>`).join('')}
    <div class="summary-total"><span>TOTAL</span><strong>S/ ${Number(d.total).toFixed(2)}</strong></div>
  `;
  document.getElementById('sale-detail-modal').classList.remove('hidden');
};

window.deleteSale = async (id) => {
  if (!confirm(`¿Seguro que deseas eliminar la venta ${id}? Esta acción liberará sus asientos.`)) return;
  const res = await fetch('/api/admin/sales/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({ id })
  });
  if (res.ok) await loadAdminData();
  else alert('No se pudo eliminar la venta.');
};

async function uploadImageFile(fileInput) {
  const file = fileInput.files[0];
  if (!file) return null;
  const ext = (file.name.split('.').pop() || 'png').toLowerCase();
  const dataUrl = await new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(reader.result);
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
  const res = await fetch('/api/admin/upload', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({ ext, data: dataUrl })
  });
  const data = await res.json();
  return res.ok ? data.url : null;
}

function updateMoviePreview() {
  const imgUrl = document.getElementById('mov-img-url').value;
  const imgEl = document.getElementById('mov-preview-img');
  if (imgUrl) { imgEl.src = imgUrl; imgEl.classList.remove('blank-img'); }
  else { imgEl.removeAttribute('src'); imgEl.classList.add('blank-img'); }
  document.getElementById('mov-preview-title').textContent = document.getElementById('mov-title').value || 'Nueva Película';
  document.getElementById('mov-preview-meta').textContent =
    `${document.getElementById('mov-dur').value || '—'} · ${document.getElementById('mov-clas').value || '—'}`;
  document.getElementById('mov-preview-badge').classList.toggle('hidden', document.getElementById('mov-prox').value !== 'true');
}

['mov-title', 'mov-dur', 'mov-clas', 'mov-prox'].forEach(id => {
  document.getElementById(id).addEventListener('input', updateMoviePreview);
  document.getElementById(id).addEventListener('change', updateMoviePreview);
});

document.getElementById('mov-file').addEventListener('change', async (e) => {
  const url = await uploadImageFile(e.target);
  if (url) {
    document.getElementById('mov-img-url').value = url;
    updateMoviePreview();
  }
});

document.getElementById('snk-file').addEventListener('change', async (e) => {
  const url = await uploadImageFile(e.target);
  if (url) document.getElementById('snk-img-url').value = url;
});

// === CRUD PELÍCULAS, DULCERÍA Y TARIFAS ===
function renderAdminCatalogLists() {
  const allMovies = [...catalog.disponibles, ...catalog.proximamente];
  document.getElementById('admin-movies-list').innerHTML = allMovies.map(m => `
    <div class="admin-item">
      <div>
        <strong>${m.titulo}</strong>
        <span class="pill-gold" style="margin-left:6px">${m.proximamente ? 'PRÓXIMAMENTE' : 'CARTELERA'}</span><br>
        <span class="muted">${m.duracion} · ${m.clasificacion}</span>
      </div>
      <div class="admin-item-actions">
        <button class="btn btn-outline btn-sm" onclick="editMovie(${m.id})">✏️ Editar</button>
        <button class="btn btn-gold btn-sm" onclick="moveMovie(${m.id}, ${!m.proximamente})">
          ${m.proximamente ? '▶ Estrenar' : '⏳ A Próximamente'}
        </button>
        <button class="btn btn-primary btn-sm" onclick="deleteMovie(${m.id})">🗑️</button>
      </div>
    </div>
  `).join('');

  document.getElementById('admin-snacks-list').innerHTML = SNACKS.map(s => `
    <div class="admin-item">
      <div><strong>${s.name}</strong><br><span class="muted">${s.code} · ${s.cat} · S/ ${Number(s.price).toFixed(2)}</span></div>
      <div class="admin-item-actions">
        <button class="btn btn-outline btn-sm" onclick="editSnack('${s.code}')">✏️ Editar</button>
        <button class="btn btn-primary btn-sm" onclick="deleteSnack('${s.code}')">🗑️</button>
      </div>
    </div>
  `).join('');
}

window.editMovie = function(id) {
  const m = [...catalog.disponibles, ...catalog.proximamente].find(x => x.id === id);
  if (!m) return;
  document.getElementById('mov-id').value = m.id;
  document.getElementById('mov-title').value = m.titulo;
  document.getElementById('mov-sinopsis').value = m.sinopsis;
  document.getElementById('mov-dur').value = m.duracion;
  document.getElementById('mov-clas').value = m.clasificacion;
  document.getElementById('mov-img-url').value = m.imagen || '';
  document.getElementById('mov-prox').value = String(m.proximamente);
  document.getElementById('mov-hor').value = (m.horarios && m.horarios[0]) ? m.horarios[0].join(', ') : '04:00 PM, 07:00 PM';
  updateMoviePreview();
};

document.getElementById('btn-clear-mov-form').onclick = () => {
  document.getElementById('add-movie-form').reset();
  document.getElementById('mov-id').value = '';
  document.getElementById('mov-img-url').value = '';
  updateMoviePreview();
};

window.moveMovie = async (id, toProx) => {
  await fetch('/api/admin/movies/move', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({ id: String(id), toProximamente: String(toProx) })
  });
  await loadInitialData();
};

window.deleteMovie = async (id) => {
  await fetch('/api/admin/movies/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({ id: String(id) })
  });
  await loadInitialData();
};

document.getElementById('btn-reset-movies').onclick = async () => {
  await fetch('/api/admin/movies/reset', { method: 'POST', headers: { 'Authorization': 'Bearer ' + adminToken } });
  await loadInitialData();
};

document.getElementById('add-movie-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('mov-msg');
  const res = await fetch('/api/admin/movies', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({
      id: document.getElementById('mov-id').value,
      titulo: document.getElementById('mov-title').value,
      sinopsis: document.getElementById('mov-sinopsis').value,
      duracion: document.getElementById('mov-dur').value,
      clasificacion: document.getElementById('mov-clas').value,
      imagen: document.getElementById('mov-img-url').value || '/imagenes/cartelera/Scream7.jpg',
      proximamente: document.getElementById('mov-prox').value,
      horarios: document.getElementById('mov-hor').value
    })
  });
  const data = await res.json();
  if (res.ok) {
    msg.className = 'msg ok';
    msg.textContent = `✅ Película "${data.titulo}" guardada.`;
    document.getElementById('mov-id').value = '';
    await loadInitialData();
  } else {
    msg.className = 'msg err';
    msg.textContent = data.error || 'Error al guardar película.';
  }
});

window.editSnack = function(code) {
  const s = SNACKS.find(x => x.code === code);
  if (!s) return;
  document.getElementById('snk-code').value = s.code;
  document.getElementById('snk-name').value = s.name;
  document.getElementById('snk-cat').value = s.cat;
  document.getElementById('snk-price').value = s.price;
  document.getElementById('snk-img-url').value = s.img || '';
};

document.getElementById('btn-clear-snk-form').onclick = () => {
  document.getElementById('snack-form').reset();
  document.getElementById('snk-img-url').value = '';
};

window.deleteSnack = async (code) => {
  await fetch('/api/admin/snacks/delete', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({ code })
  });
  await loadInitialData();
};

document.getElementById('btn-reset-snacks').onclick = async () => {
  await fetch('/api/admin/snacks/reset', { method: 'POST', headers: { 'Authorization': 'Bearer ' + adminToken } });
  await loadInitialData();
};

document.getElementById('snack-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('snk-msg');
  const res = await fetch('/api/admin/snacks', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({
      code: document.getElementById('snk-code').value,
      name: document.getElementById('snk-name').value,
      cat: document.getElementById('snk-cat').value,
      price: document.getElementById('snk-price').value,
      img: document.getElementById('snk-img-url').value || '/imagenes/comida/Combo1.png'
    })
  });
  if (res.ok) {
    msg.className = 'msg ok';
    msg.textContent = '✅ Producto de dulcería guardado.';
    await loadInitialData();
  } else {
    msg.className = 'msg err';
    msg.textContent = 'Error al guardar producto.';
  }
});

function loadPricingToForm() {
  document.getElementById('pr-adulto').value = PRICING.adulto;
  document.getElementById('pr-nino').value = PRICING.nino;
  document.getElementById('pr-mayor').value = PRICING.mayor;
  document.getElementById('pr-d0').value = PRICING.d0;
  document.getElementById('pr-d1').value = PRICING.d1;
  document.getElementById('pr-d2').value = PRICING.d2;
}

document.getElementById('pricing-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const msg = document.getElementById('pr-msg');
  const res = await fetch('/api/admin/pricing', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + adminToken },
    body: JSON.stringify({
      adulto: document.getElementById('pr-adulto').value,
      nino: document.getElementById('pr-nino').value,
      mayor: document.getElementById('pr-mayor').value,
      d0: document.getElementById('pr-d0').value,
      d1: document.getElementById('pr-d1').value,
      d2: document.getElementById('pr-d2').value
    })
  });
  if (res.ok) {
    msg.className = 'msg ok';
    msg.textContent = '✅ Tarifas y descuentos actualizados en tiempo real.';
    await loadInitialData();
  }
});

async function loadMonitoring() {
  const [hRes, mRes] = await Promise.all([fetch('/health'), fetch('/metrics')]);
  const h = await hRes.json();
  const m = await mRes.json();
  document.getElementById('mon-status').textContent = h.status;
  document.getElementById('mon-db').textContent = h.database;
  document.getElementById('mon-ram').textContent = `${h.heapUsedMb} / ${h.heapMaxMb} MB (${h.heapUsagePercent}%)`;
  document.getElementById('mon-req').textContent = m.httpRequests;
  document.getElementById('mon-json').textContent = JSON.stringify({ health: h, metrics: m }, null, 2);
}

document.getElementById('btn-refresh-mon').onclick = loadMonitoring;

loadInitialData();
