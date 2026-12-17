export function emptyItem() {
  return { descripcion: '', cantidad: 1, precio: '' };
}

function num(value) {
  const parsed = parseFloat(value);
  return Number.isFinite(parsed) ? parsed : 0;
}

function round2(value) {
  return Math.round((value + Number.EPSILON) * 100) / 100;
}

export function lineTotal(item) {
  return round2(num(item.cantidad) * num(item.precio));
}

export function computeTotal(items) {
  return round2(items.reduce((sum, item) => sum + lineTotal(item), 0));
}

export function describeItems(items) {
  return items
    .filter((item) => String(item.descripcion ?? '').trim())
    .map((item) => {
      const cantidad = num(item.cantidad);
      return `${String(item.descripcion).trim()} x${cantidad > 0 ? cantidad : 1}`;
    })
    .join(', ');
}
