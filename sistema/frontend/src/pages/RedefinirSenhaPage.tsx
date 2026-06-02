import { useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, mensagemErro } from '../lib/api';

export function RedefinirSenhaPage() {
  const [params] = useSearchParams();
  const token = params.get('token') ?? '';
  const [novaSenha, setNovaSenha] = useState('');
  const [confirma, setConfirma] = useState('');
  const [ok, setOk] = useState(false);
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setErro('');
    if (novaSenha !== confirma) {
      setErro('As senhas não conferem');
      return;
    }
    setEnviando(true);
    try {
      await api.post('/auth/redefinir-senha', { token, novaSenha });
      setOk(true);
    } catch (err) {
      setErro(mensagemErro(err));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="centro-tela">
      <div className="card-form">
        <h1>Redefinir senha</h1>
        {!token ? (
          <div className="alerta-erro">Link inválido (sem token).</div>
        ) : ok ? (
          <>
            <p className="subtitulo">Senha redefinida com sucesso.</p>
            <Link className="btn-primario" to="/login">Ir para o login</Link>
          </>
        ) : (
          <form onSubmit={handleSubmit}>
            <label>
              Nova senha
              <input type="password" value={novaSenha} onChange={(e) => setNovaSenha(e.target.value)}
                     minLength={8} required autoFocus />
            </label>
            <label>
              Confirmar senha
              <input type="password" value={confirma} onChange={(e) => setConfirma(e.target.value)}
                     minLength={8} required />
            </label>
            {erro && <div className="alerta-erro">{erro}</div>}
            <button className="btn-primario" type="submit" disabled={enviando}>
              {enviando ? 'Salvando…' : 'Redefinir'}
            </button>
          </form>
        )}
      </div>
    </div>
  );
}
