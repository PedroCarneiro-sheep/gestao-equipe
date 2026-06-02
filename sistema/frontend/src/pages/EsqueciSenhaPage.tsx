import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { api, mensagemErro } from '../lib/api';

export function EsqueciSenhaPage() {
  const [email, setEmail] = useState('');
  const [enviado, setEnviado] = useState(false);
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setErro('');
    setEnviando(true);
    try {
      await api.post('/auth/esqueci-senha', { email });
      setEnviado(true);
    } catch (err) {
      setErro(mensagemErro(err));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="centro-tela">
      <div className="card-form">
        <h1>Recuperar senha</h1>
        {enviado ? (
          <>
            <p className="subtitulo">
              Se o email existir, enviamos um link para redefinir a senha (válido por 1 hora).
            </p>
            <Link className="link-secundario" to="/login">Voltar ao login</Link>
          </>
        ) : (
          <form onSubmit={handleSubmit}>
            <label>
              Email
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
            </label>
            {erro && <div className="alerta-erro">{erro}</div>}
            <button className="btn-primario" type="submit" disabled={enviando}>
              {enviando ? 'Enviando…' : 'Enviar link'}
            </button>
            <Link className="link-secundario" to="/login">Voltar ao login</Link>
          </form>
        )}
      </div>
    </div>
  );
}
