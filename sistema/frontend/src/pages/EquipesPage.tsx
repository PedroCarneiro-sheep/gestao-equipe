import { useState, type FormEvent, type ReactNode } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, mensagemErro } from '../lib/api';
import { usePermissao } from '../auth/usePermissao';
import type { Departamento, Equipe, Usuario } from '../types';

export function EquipesPage() {
  const { podeGerenciarEquipes, podeAlocarMembros } = usePermissao();
  const qc = useQueryClient();
  const [aberto, setAberto] = useState<string | null>(null);

  const { data: equipes, isLoading, isError } = useQuery({
    queryKey: ['equipes'],
    queryFn: async () => (await api.get<Equipe[]>('/equipes')).data,
  });

  const toggleAtivo = useMutation({
    mutationFn: (e: Equipe) =>
      api.put(`/equipes/${e.id}`, {
        nome: e.nome, liderId: e.liderId, gerenteId: e.gerenteId,
        departamentoId: e.departamentoId, ativo: !e.ativo,
      }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['equipes'] }),
    onError: (err) => alert(mensagemErro(err)),
  });

  return (
    <div className="page">
      <h1>Equipes</h1>

      {podeGerenciarEquipes && <FormNovaEquipe />}

      {isLoading && <p>Carregando…</p>}
      {isError && <div className="alerta-erro">Falha ao carregar equipes.</div>}

      {equipes && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Nome</th><th>Líder</th><th>Gerente</th><th>Departamento</th>
              <th>Membros</th><th>Status</th><th></th>
            </tr>
          </thead>
          <tbody>
            {equipes.map((e) => (
              <Linhas key={e.id}>
                <tr className={e.ativo ? '' : 'linha-inativa'}>
                  <td>{e.nome}</td>
                  <td>{e.liderNome ?? '—'}</td>
                  <td>{e.gerenteNome ?? '—'}</td>
                  <td>{e.departamentoNome ?? '—'}</td>
                  <td>{e.qtdMembros}</td>
                  <td>
                    <span className={e.ativo ? 'badge-ativo' : 'badge-inativo'}>
                      {e.ativo ? 'Ativa' : 'Inativa'}
                    </span>
                  </td>
                  <td>
                    {podeAlocarMembros && (
                      <button className="btn-link" onClick={() => setAberto(aberto === e.id ? null : e.id)}>
                        {aberto === e.id ? 'Ocultar' : 'Membros'}
                      </button>
                    )}
                    {podeGerenciarEquipes && (
                      <button className="btn-link" disabled={toggleAtivo.isPending}
                              onClick={() => toggleAtivo.mutate(e)}>
                        {e.ativo ? 'Desativar' : 'Ativar'}
                      </button>
                    )}
                  </td>
                </tr>
                {aberto === e.id && podeAlocarMembros && (
                  <tr>
                    <td colSpan={7}>
                      <MembrosEquipe equipe={e} />
                    </td>
                  </tr>
                )}
              </Linhas>
            ))}
            {equipes.length === 0 && <tr><td colSpan={7}>Nenhuma equipe cadastrada.</td></tr>}
          </tbody>
        </table>
      )}
    </div>
  );
}

function Linhas({ children }: { children: ReactNode }) {
  return <>{children}</>;
}

function FormNovaEquipe() {
  const qc = useQueryClient();
  const { isAdmin } = usePermissao();
  const [nome, setNome] = useState('');
  const [liderId, setLiderId] = useState('');
  const [gerenteId, setGerenteId] = useState('');
  const [departamentoId, setDepartamentoId] = useState('');
  const [erro, setErro] = useState('');

  const { data: usuarios } = useQuery({
    queryKey: ['usuarios'],
    queryFn: async () => (await api.get<Usuario[]>('/usuarios')).data,
  });
  const { data: departamentos } = useQuery({
    queryKey: ['departamentos'],
    queryFn: async () => (await api.get<Departamento[]>('/departamentos')).data,
  });

  const lideres = (usuarios ?? []).filter((u) => u.nivel === 'LIDER' && u.ativo);
  const gerentes = (usuarios ?? []).filter((u) => u.nivel === 'GERENTE' && u.ativo);
  const deptsAtivos = (departamentos ?? []).filter((d) => d.ativo);

  const criar = useMutation({
    mutationFn: () =>
      api.post('/equipes', {
        nome,
        liderId,
        gerenteId: isAdmin ? gerenteId || null : null,
        departamentoId: departamentoId || null,
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['equipes'] });
      setNome(''); setLiderId(''); setGerenteId(''); setDepartamentoId(''); setErro('');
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
      <h2>Nova equipe</h2>
      <div className="form-linha">
        <input placeholder="Nome" value={nome} onChange={(e) => setNome(e.target.value)} required />

        <select value={liderId} onChange={(e) => setLiderId(e.target.value)} required>
          <option value="">Líder…</option>
          {lideres.map((l) => <option key={l.id} value={l.id}>{l.nome}</option>)}
        </select>

        {isAdmin && (
          <select value={gerenteId} onChange={(e) => setGerenteId(e.target.value)} required>
            <option value="">Gerente…</option>
            {gerentes.map((g) => <option key={g.id} value={g.id}>{g.nome}</option>)}
          </select>
        )}

        <select value={departamentoId} onChange={(e) => setDepartamentoId(e.target.value)}>
          <option value="">Departamento (opcional)</option>
          {deptsAtivos.map((d) => <option key={d.id} value={d.id}>{d.nome}</option>)}
        </select>

        <button className="btn-primario" type="submit" disabled={criar.isPending}>
          {criar.isPending ? 'Criando…' : 'Criar'}
        </button>
      </div>
      {!isAdmin && <small>Você será o gerente desta equipe.</small>}
      {erro && <div className="alerta-erro">{erro}</div>}
    </form>
  );
}

function MembrosEquipe({ equipe }: { equipe: Equipe }) {
  const qc = useQueryClient();
  const [novoMembro, setNovoMembro] = useState('');
  const [erro, setErro] = useState('');

  // Membros atuais derivados da lista de usuarios visiveis (escopada no backend).
  const { data: usuarios } = useQuery({
    queryKey: ['usuarios'],
    queryFn: async () => (await api.get<Usuario[]>('/usuarios')).data,
  });
  // Membros que podem ser adicionados (sem equipe ou ja em equipes do usuario).
  const { data: alocaveis } = useQuery({
    queryKey: ['alocaveis'],
    queryFn: async () => (await api.get<Usuario[]>('/usuarios/alocaveis')).data,
  });

  const membrosAtuais = (usuarios ?? []).filter((u) => u.equipeId === equipe.id);
  const candidatos = (alocaveis ?? []).filter((u) => u.equipeId !== equipe.id);

  const invalidar = () => {
    qc.invalidateQueries({ queryKey: ['usuarios'] });
    qc.invalidateQueries({ queryKey: ['alocaveis'] });
    qc.invalidateQueries({ queryKey: ['equipes'] });
  };

  const alocar = useMutation({
    mutationFn: (usuarioId: string) => api.put(`/usuarios/${usuarioId}/equipe`, { equipeId: equipe.id }),
    onSuccess: () => { invalidar(); setNovoMembro(''); setErro(''); },
    onError: (err) => setErro(mensagemErro(err)),
  });
  const remover = useMutation({
    mutationFn: (usuarioId: string) => api.put(`/usuarios/${usuarioId}/equipe`, { equipeId: null }),
    onSuccess: () => { invalidar(); setErro(''); },
    onError: (err) => setErro(mensagemErro(err)),
  });

  return (
    <div className="sub-bloco">
      <h3>Membros de {equipe.nome}</h3>
      {membrosAtuais.length === 0 && <p>Nenhum membro alocado.</p>}
      {membrosAtuais.length > 0 && (
        <ul className="lista-simples">
          {membrosAtuais.map((m) => (
            <li key={m.id}>
              {m.nome} <small>{m.email}</small>
              <button className="btn-link" disabled={remover.isPending}
                      onClick={() => remover.mutate(m.id)}>remover</button>
            </li>
          ))}
        </ul>
      )}

      <div className="form-linha">
        <select value={novoMembro} onChange={(e) => setNovoMembro(e.target.value)}>
          <option value="">Adicionar membro…</option>
          {candidatos.map((c) => (
            <option key={c.id} value={c.id}>
              {c.nome}{c.equipeId ? ' (em outra equipe)' : ' (sem equipe)'}
            </option>
          ))}
        </select>
        <button className="btn-primario" disabled={!novoMembro || alocar.isPending}
                onClick={() => alocar.mutate(novoMembro)}>
          Adicionar
        </button>
      </div>
      {erro && <div className="alerta-erro">{erro}</div>}
    </div>
  );
}
