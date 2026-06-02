import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, mensagemErro } from '../lib/api';
import { usePermissao } from '../auth/usePermissao';
import { NIVEL_LABEL, type Nivel, type Usuario } from '../types';

export function UsuariosPage() {
  const qc = useQueryClient();
  const { niveisQuePodeCriar, podeCriarUsuarios, podeEditarUsuarios } = usePermissao();

  const { data: usuarios, isLoading, isError } = useQuery({
    queryKey: ['usuarios'],
    queryFn: async () => (await api.get<Usuario[]>('/usuarios')).data,
  });

  const toggleAtivo = useMutation({
    mutationFn: (u: Usuario) =>
      api.put(`/usuarios/${u.id}`, { nome: u.nome, ativo: !u.ativo }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['usuarios'] }),
  });

  return (
    <div className="page">
      <h1>Usuários</h1>

      {podeCriarUsuarios && <FormNovoUsuario niveis={niveisQuePodeCriar} />}

      {isLoading && <p>Carregando…</p>}
      {isError && <div className="alerta-erro">Falha ao carregar usuários.</div>}

      {usuarios && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Nome</th><th>Email</th><th>Nível</th><th>Status</th>
              {podeEditarUsuarios && <th></th>}
            </tr>
          </thead>
          <tbody>
            {usuarios.map((u) => (
              <tr key={u.id} className={u.ativo ? '' : 'linha-inativa'}>
                <td>{u.nome}</td>
                <td>{u.email}</td>
                <td>{NIVEL_LABEL[u.nivel]}</td>
                <td>
                  <span className={u.ativo ? 'badge-ativo' : 'badge-inativo'}>
                    {u.ativo ? 'Ativo' : 'Inativo'}
                  </span>
                </td>
                {podeEditarUsuarios && (
                  <td>
                    <button className="btn-link" disabled={toggleAtivo.isPending}
                            onClick={() => toggleAtivo.mutate(u)}>
                      {u.ativo ? 'Desativar' : 'Ativar'}
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}

function FormNovoUsuario({ niveis }: { niveis: Nivel[] }) {
  const qc = useQueryClient();
  const [nome, setNome] = useState('');
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [nivel, setNivel] = useState<Nivel>(niveis[0]);
  const [erro, setErro] = useState('');

  const criar = useMutation({
    mutationFn: () => api.post('/usuarios', { nome, email, senha, nivel }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['usuarios'] });
      setNome(''); setEmail(''); setSenha(''); setNivel(niveis[0]); setErro('');
    },
    onError: (err) => setErro(mensagemErro(err)),
  });

  function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setErro('');
    criar.mutate();
  }

  return (
    <form className="form-inline" onSubmit={handleSubmit}>
      <h2>Novo usuário</h2>
      <div className="form-linha">
        <input placeholder="Nome" value={nome} onChange={(e) => setNome(e.target.value)} required />
        <input type="email" placeholder="Email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        <input type="password" placeholder="Senha (mín. 8)" value={senha}
               onChange={(e) => setSenha(e.target.value)} minLength={8} required />
        <select value={nivel} onChange={(e) => setNivel(e.target.value as Nivel)}>
          {niveis.map((n) => <option key={n} value={n}>{NIVEL_LABEL[n]}</option>)}
        </select>
        <button className="btn-primario" type="submit" disabled={criar.isPending}>
          {criar.isPending ? 'Criando…' : 'Criar'}
        </button>
      </div>
      {erro && <div className="alerta-erro">{erro}</div>}
    </form>
  );
}
