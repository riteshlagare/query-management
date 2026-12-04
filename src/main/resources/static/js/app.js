// Small helper: live character counter for any textarea that has data-max.
document.querySelectorAll('textarea[data-max]').forEach(function (area) {
  var counter = document.createElement('div');
  counter.className = 'muted';
  area.parentNode.appendChild(counter);
  function update() { counter.textContent = area.value.length + ' / ' + area.dataset.max; }
  area.addEventListener('input', update);
  update();
});
