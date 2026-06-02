import { useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { mensagemErro } from '../lib/api';

export function LoginPage() {
  const { usuario, carregando, login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);

  if (!carregando && usuario) {
    return <Navigate to="/" replace />;
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setErro('');
    setEnviando(true);
    try {
      await login(email, senha);
      navigate('/');
    } catch (err) {
      setErro(mensagemErro(err, 'Falha no login'));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="centro-tela">
      <form className="card-form" onSubmit={handleSubmit}>
        <h1>Entrar</h1>
        <p className="subtitulo">Gestão de Equipe</p>

        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)}
                 autoComplete="username" required autoFocus />
        </label>
        <label>
          Senha
          <input type="password" value={senha} onChange={(e) => setSenha(e.target.value)}
                 autoComplete="current-password" required />
        </label>

        {erro && <div className="alerta-erro">{erro}</div>}

        <button className="btn-primario" type="submit" disabled={enviando}>
          {enviando ? 'Entrando…' : 'Entrar'}
        </button>

        <Link className="link-secundario" to="/esqueci-senha">Esqueci minha senha</Link>
      </form>
    </div>
  );
}
