/* TV4 Week 1: front-end seat demo; no database writes. */
(() => {
 const grid=document.getElementById('seat-grid');if(!grid)return;
 const price=75000, selected=new Set(),booked=new Set(['A3','C7','F5','H10']),held=new Set(['B4','E6','G8']);
 const money=n=>new Intl.NumberFormat('vi-VN').format(n)+' đ';
 for(let row=0;row<8;row++){
  const letter=String.fromCharCode(65+row);
  const left=document.createElement('span');left.className='seat-row-label';left.textContent=letter;grid.append(left);
  for(let col=1;col<=12;col++){
   const id=letter+col,b=document.createElement('button');b.type='button';b.textContent=col;
   b.className='seat '+(booked.has(id)?'booked':held.has(id)?'held':row>=4?'vip':'normal');
   b.disabled=booked.has(id)||held.has(id);b.setAttribute('aria-label','Ghế '+id);b.setAttribute('aria-pressed','false');
   b.addEventListener('click',()=>{if(selected.has(id))selected.delete(id);else if(selected.size<8)selected.add(id);else{alert('Chỉ được chọn tối đa 8 ghế.');return;}b.classList.toggle('selected',selected.has(id));b.setAttribute('aria-pressed',String(selected.has(id)));update()});grid.append(b);
  }
  const right=document.createElement('span');right.className='seat-row-label';right.textContent=letter;grid.append(right);
 }
 function update(){const s=[...selected].sort((a,b)=>a.localeCompare(b,'en',{numeric:true}));document.getElementById('chosen').textContent=s.join(', ')||'Chưa chọn';document.getElementById('count').textContent=String(s.length);document.getElementById('total').textContent=money(s.length*price);document.getElementById('continue').disabled=!s.length}
 document.getElementById('continue').addEventListener('click',()=>{if(!selected.size)return;location.href='/booking/demo/confirm?seats='+encodeURIComponent([...selected].join(','))});
 const deadline=Date.now()+600000,timer=document.getElementById('timer');
 function tick(){const remain=Math.max(0,Math.ceil((deadline-Date.now())/1000));timer.textContent=String(Math.floor(remain/60)).padStart(2,'0')+':'+String(remain%60).padStart(2,'0');if(!remain){clearInterval(interval);grid.querySelectorAll('button').forEach(b=>b.disabled=true);document.getElementById('continue').disabled=true;timer.textContent='Hết giờ'}}
 const interval=setInterval(tick,1000);tick();update();
})();
