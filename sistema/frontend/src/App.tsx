import { Routes, Route, Link } from 'react-router-dom';

function Home() {
  const tenant = window.location.hostname.split('.')[0];
  return (
    <div className="page">
      <h1>Sistema de Gestao de Equipe</h1>
      <p>Tenant detectado pelo subdominio: <code>{tenant}</code></p>
      <p>Bootstrap da Fase 0 OK. Pronto para Fase 1 (multi-tenant infra).</p>
      <nav>
        <Link to="/">Home</Link>
      </nav>
    </div>
  );
}

export function App() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
    </Routes>
  );
}
