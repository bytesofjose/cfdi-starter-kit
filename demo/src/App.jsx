import { useState } from 'react';

export default function App() {
  const [form, setForm] = useState({
    emisorRfc: 'AAA010101AAA',
    receptorRfc: 'BBB020202BBB',
    total: '100.00',
    concepto: 'Venta'
  });
  const [motivo, setMotivo] = useState('02');
  const [folio, setFolio] = useState(null);
  const [error, setError] = useState(null);

  function field(name) {
    return (event) => setForm({ ...form, [name]: event.target.value });
  }

  async function call(path, options) {
    setError(null);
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
    }
  }

  async function stamp() {
    const data = await call('/api/stamp', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ ...form, total: Number(form.total) })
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
          <label className="form-label">RFC emisor</label>
          <input className="form-control mb-2" value={form.emisorRfc} onChange={field('emisorRfc')} />
          <label className="form-label">RFC receptor</label>
          <input className="form-control mb-2" value={form.receptorRfc} onChange={field('receptorRfc')} />
          <label className="form-label">Total</label>
          <input className="form-control mb-2" type="number" step="0.01" value={form.total} onChange={field('total')} />
          <label className="form-label">Concepto</label>
          <input className="form-control mb-3" value={form.concepto} onChange={field('concepto')} />
          <button className="btn btn-primary" onClick={stamp}>Timbrar</button>
        </div>
      </div>
      {folio && (
        <div className="card mb-3">
          <div className="card-body">
            <p className="mb-1"><strong>UUID:</strong> {folio.uuid}</p>
            <p className="mb-3"><strong>Estado:</strong> {folio.estado}</p>
            <button className="btn btn-secondary me-2" onClick={verify}>Verificar</button>
            <select className="form-select d-inline-block w-auto me-2" value={motivo} onChange={(e) => setMotivo(e.target.value)}>
              <option value="01">01</option>
              <option value="02">02</option>
              <option value="03">03</option>
              <option value="04">04</option>
              <option value="99">99</option>
            </select>
            <button className="btn btn-danger" onClick={cancel}>Cancelar</button>
          </div>
        </div>
      )}
      {error && <div className="alert alert-danger">{error}</div>}
    </main>
  );
}
