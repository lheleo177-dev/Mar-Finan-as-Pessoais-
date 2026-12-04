if ('serviceWorker' in navigator) navigator.serviceWorker.register('/sw.js').catch(console.warn);
window.addEventListener('beforeinstallprompt', event => {
 event.preventDefault();
 const button=document.createElement('button');
 button.className='secondary-btn'; button.textContent='Instalar Maré';
 document.querySelector('.top-actions').prepend(button);
 button.onclick=async()=>{await event.prompt();await event.userChoice;button.remove()};
});