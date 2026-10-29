/* Week 1: demo data only. Replace with backend SeatDTO in Week 2. */
(() => {
  const grid = document.getElementById('seat-grid');
  if (!grid) return;
  const price = 75000, selected = new Set();
  const booked = new Set(['A3','C7','F5','H10']);
  const held = new Set(['B4','E6','G8']);
  const money = n => new Intl.NumberFormat('vi-VN').format(n) + ' đ';
  for (let row = 0; row < 8; row++) for (let col = 1; col <= 12; col++) {
    const id = String.fromCharCode(65 + row) + col;
    const button = document.createElement('button');
    button.type = 'button'; button.textContent = id;
    button.className = 'seat ' + (booked.has(id) ? 'booked' : held.has(id) ? 'held' : row >= 4 ? 'vip' : 'normal');
    button.disabled = booked.has(id) || held.has(id);
    button.setAttribute('aria-label', 'Ghế ' + id);
    button.setAttribute('aria-pressed', 'false');
    button.onclick = () => {
      if (selected.has(id)) selected.delete(id);
      else if (selected.size < 8) selected.add(id);
      else { alert('Chỉ được chọn tối đa 8 ghế.'); return; }
      button.classList.toggle('selected', selected.has(id));
      button.setAttribute('aria-pressed', String(selected.has(id)));
      update();
    };
    grid.appendChild(button);
  }
  function update() {
    const seats = [...selected].sort((a,b) => a.localeCompare(b, 'en', {numeric:true}));
    document.getElementById('chosen').textContent = seats.join(', ') || 'Chưa chọn';
    document.getElementById('count').textContent = String(seats.length);
    document.getElementById('total').textContent = money(seats.length * price);
    document.getElementById('continue').disabled = !seats.length;
  }
  document.getElementById('continue').onclick = () => {
    const seats = [...selected];
    const url = '/booking/demo/confirm?seats=' + encodeURIComponent(seats.join(',')) + '&price=' + price;
    window.location.href = url;
  };
  const deadline = Date.now() + 10 * 60 * 1000;
  const timer = document.getElementById('timer');
  const countdown = setInterval(() => {
    const remaining = Math.max(0, Math.ceil((deadline - Date.now()) / 1000));
    if (timer) timer.textContent = String(Math.floor(remaining / 60)).padStart(2, '0') + ':' + String(remaining % 60).padStart(2, '0');
    if (remaining === 0) {
      clearInterval(countdown);
      document.querySelectorAll('.seat').forEach(button => button.disabled = true);
      document.getElementById('continue').disabled = true;
      if (timer) timer.textContent = 'Hết giờ';
    }
  }, 1000);
  update();
})();
