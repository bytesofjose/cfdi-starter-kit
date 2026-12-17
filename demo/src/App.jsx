import { useState } from 'react';
import { emptyItem, computeTotal, describeItems } from './items.js';

export default function App() {
  const [form, setForm] = useState({
    emisorRfc: 'AAA010101AAA',
    receptorRfc: 'BBB020202BBB'
  });
  const [items, setItems] = useState([emptyItem()]);
  const [motivo, setMotivo] = useState('02');
  const [folio, setFolio] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const total = computeTotal(items);
  const concepto = describeItems(items);

  function field(name) {
    return (event) => setForm({ ...form, [name]: event.target.value });
  }

  function itemField(index, name) {
    return (event) =>
      setItems(items.map((item, i) => (i === index ? { ...item, [name]: event.target.value } : item)));
  }

  function addItem() {
    setItems([...items, emptyItem()]);
  }

  function removeItem(index) {
    setItems(items.filter((_, i) => i !== index));
  }

  async function call(path, options) {
    setError(null);
    setBusy(true);
    try {
      const response = await fetch(path, options);
      const data = await response.json();
      if (!response.ok) {
        throw new Error(data.message || `HTTP ${response.status}`);
      }
      return data;
    } catch (err) {
      setError(err.message);
      return null;
    } finally {
      setBusy(false);
    }
  }

  async function stamp() {
    if (!concepto || total <= 0) {
      setError('Agrega al menos un concepto con precio mayor a cero.');
      return;
    }
    const data = await call('/api/stamp', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ ...form, total, concepto })
    });
    if (data) setFolio(data);
  }

  async function verify() {
    if (!folio) return;
    const data = await call(`/api/verify/${folio.uuid}`);
    if (data) setFolio({ ...folio, estado: data.estado });
  }

  async function cancel() {
    if (!folio) return;
    const data = await call(`/api/cancel/${folio.uuid}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ motivo })
    });
    if (data) setFolio({ ...folio, estado: data.estado });
  }

  return (
    <main className="container py-4">
      <h1 className="mb-4">CFDI Starter — Demo</h1>
      <div className="card mb-3">
        <div className="card-body">
          <label className="form-label" htmlFor="emisorRfc">RFC emisor</label>
          <input id="emisorRfc" className="form-control mb-2" value={form.emisorRfc} onChange={field('emisorRfc')} />
          <label className="form-label" htmlFor="receptorRfc">RFC receptor</label>
          <input id="receptorRfc" className="form-control mb-2" value={form.receptorRfc} onChange={field('receptorRfc')} />

          <p className="form-label">Conceptos</p>
          {items.map((item, index) => (
            <div className="row g-2 mb-2" key={index}>
              <div className="col-md-5">
                <label className="visually-hidden" htmlFor={`desc-${index}`}>Descripción {index + 1}</label>
                <input
                  id={`desc-${index}`}
                  className="form-control"
                  placeholder="Descripción"
                  value={item.descripcion}
                  onChange={itemField(index, 'descripcion')}
                />
              </div>
              <div className="col-md-2">
                <label className="visually-hidden" htmlFor={`cant-${index}`}>Cantidad {index + 1}</label>
                <input
                  id={`cant-${index}`}
                  className="form-control"
                  type="number"
                  min="0"
                  step="1"
                  placeholder="Cantidad"
                  value={item.cantidad}
                  onChange={itemField(index, 'cantidad')}
                />
              </div>
              <div className="col-md-3">
                <label className="visually-hidden" htmlFor={`precio-${index}`}>Precio {index + 1}</label>
                <input
                  id={`precio-${index}`}
                  className="form-control"
                  type="number"
                  min="0"
                  step="0.01"
                  placeholder="Precio"
                  value={item.precio}
                  onChange={itemField(index, 'precio')}
                />
              </div>
              <div className="col-md-2 d-grid">
                <button
                  className="btn btn-outline-danger"
                  onClick={() => removeItem(index)}
                  disabled={busy || items.length === 1}
                >
                  Quitar
                </button>
              </div>
            </div>
          ))}
          <button className="btn btn-outline-secondary mb-3" onClick={addItem} disabled={busy}>
            Agregar concepto
          </button>

          <p className="mb-3"><strong>Total:</strong> {total.toFixed(2)}</p>
          <button className="btn btn-primary" onClick={stamp} disabled={busy}>
            {busy ? 'Procesando…' : 'Timbrar'}
          </button>
        </div>
      </div>
      {folio && (
        <div className="card mb-3">
          <div className="card-body">
            <p className="mb-1"><strong>UUID:</strong> {folio.uuid}</p>
            <p className="mb-3"><strong>Estado:</strong> {folio.estado}</p>
            <button className="btn btn-secondary me-2" onClick={verify} disabled={busy}>Verificar</button>
            <label className="visually-hidden" htmlFor="motivo">Motivo de cancelación</label>
            <select id="motivo" className="form-select d-inline-block w-auto me-2" value={motivo} onChange={(e) => setMotivo(e.target.value)}>
              <option value="01">01</option>
              <option value="02">02</option>
              <option value="03">03</option>
              <option value="04">04</option>
              <option value="99">99</option>
            </select>
            <button className="btn btn-danger" onClick={cancel} disabled={busy}>Cancelar</button>
          </div>
        </div>
      )}
      {error && <div className="alert alert-danger">{error}</div>}
    </main>
  );
}
