/* Week 1 demo: client-side selection only. */
document.querySelectorAll('#booking-dates .date-tile').forEach(b=>b.addEventListener('click',()=>{document.querySelectorAll('#booking-dates .date-tile').forEach(x=>x.classList.remove('active'));b.classList.add('active')}));
const cinemaSearch=document.getElementById('cinema-search');if(cinemaSearch)cinemaSearch.addEventListener('input',()=>{const q=cinemaSearch.value.toLocaleLowerCase('vi');document.querySelectorAll('[data-cinema]').forEach(c=>c.hidden=!c.dataset.cinema.includes(q))});
