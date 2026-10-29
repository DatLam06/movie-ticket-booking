/* Week 1 demonstration countdown; real expires_at comes from Booking in Week 3. */
(() => {
 const params = new URLSearchParams(location.search);
 const seats = (params.get('seats') || '').split(',').filter(x => /^[A-H](?:[1-9]|1[0-2])$/.test(x)).slice(0,8);
 const price = 75000;
 document.getElementById('chosen').textContent = seats.join(', ') || 'Chưa chọn ghế';
 document.getElementById('count').textContent = String(seats.length);
 document.getElementById('total').textContent = new Intl.NumberFormat('vi-VN').format(seats.length * price) + ' đ';
 const deadline = Date.now() + 10 * 60 * 1000;
 function tick() {
   const remaining = Math.max(0, Math.ceil((deadline - Date.now()) / 1000));
   document.getElementById('timer').textContent = String(Math.floor(remaining/60)).padStart(2,'0') + ':' + String(remaining%60).padStart(2,'0');
   if (remaining === 0) { clearInterval(interval); document.getElementById('demo-pay').disabled = true; document.getElementById('notice').textContent = 'Đã hết thời gian giữ ghế (mô phỏng).'; }
 }
 const interval = setInterval(tick, 1000); tick();
 document.getElementById('demo-pay').onclick = ()=> alert('Bản giao diện Tuần 1: chức năng thanh toán do TV5 thực hiện ở tuần sau.');
})();
