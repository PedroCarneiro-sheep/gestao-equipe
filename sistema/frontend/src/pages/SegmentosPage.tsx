import { useState, type FormEvent, type ReactNode } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, mensagemErro } from '../lib/api';
import { usePermissao } from '../auth/usePermissao';
import {
  PERIODICIDADE_LABEL,
  type Periodicidade,
  type SegmentoServico,
  type TarefaPadrao,
} from '../types';

export function SegmentosPage() {
  const qc = useQueryClient();
  const { podeGerenciarSegmentos } = usePermissao();
  const [aberto, setAberto] = useState<string | null>(null);

  const { data: segmentos, isLoading, isError } = useQuery({
    queryKey: ['segmentos'],
    queryFn: async () => (await api.get<SegmentoServico[]>('/segmentos-servico')).data,
  });

  const toggleAtivo = useMutation({
    mutationFn: (s: SegmentoServico) =>
      api.put(`/segmentos-servico/${s.id}`, { nome: s.nome, descricao: s.descricao, ativo: !s.ativo }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['segmentos'] }),
  });

  return (
    <div className="page">
      <h1>Segmentos de serviço</h1>

      {podeGerenciarSegmentos && <FormNovoSegmento />}

      {isLoading && <p>Carregando…</p>}
      {isError && <div className="alerta-erro">Falha ao carregar segmentos.</div>}

      {segmentos && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Nome</th><th>Descrição</th><th>Status</th><th></th>
              {podeGerenciarSegmentos && <th></th>}
            </tr>
          </thead>
          <tbody>
            {segmentos.map((s) => (
              <Fragmento key={s.id}>
                <tr className={s.ativo ? '' : 'linha-inativa'}>
                  <td>{s.nome}</td>
                  <td>{s.descricao ?? '—'}</td>
                  <td>
                    <span className={s.ativo ? 'badge-ativo' : 'badge-inativo'}>
                      {s.ativo ? 'Ativo' : 'Inativo'}
                    </span>
                  </td>
                  <td>
                    <button className="btn-link" onClick={() => setAberto(aberto === s.id ? null : s.id)}>
                      {aberto === s.id ? 'Ocultar tarefas' : 'Tarefas padrão'}
                    </button>
                  </td>
                  {podeGerenciarSegmentos && (
                    <td>
                      <button className="btn-link" disabled={toggleAtivo.isPending}
                              onClick={() => toggleAtivo.mutate(s)}>
                        {s.ativo ? 'Desativar' : 'Ativar'}
                      </button>
                    </td>
                  )}
                </tr>
                {aberto === s.id && (
                  <tr>
                    <td colSpan={podeGerenciarSegmentos ? 5 : 4}>
                      <TarefasPadraoSegmento segmentoId={s.id} podeGerenciar={podeGerenciarSegmentos} />
                    </td>
                  </tr>
                )}
              </Fragmento>
            ))}
            {segmentos.length === 0 && (
              <tr><td colSpan={5}>Nenhum segmento cadastrado.</td></tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}

// Wrapper pra agrupar 2 <tr> sem quebrar o <tbody> (React.Fragment com key).
function Fragmento({ children }: { children: ReactNode }) {
  return <>{children}</>;
}

function FormNovoSegmento() {
  const qc = useQueryClient();
  const [nome, setNome] = useState('');
  const [descricao, setDescricao] = useState('');
  const [erro, setErro] = useState('');

  const criar = useMutation({
    mutationFn: () => api.post('/segmentos-servico', { nome, descricao }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['segmentos'] });
      setNome(''); setDescricao(''); setErro('');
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
      <h2>Novo segmento</h2>
      <div className="form-linha">
        <input placeholder="Nome" value={nome} onChange={(e) => setNome(e.target.value)} required />
        <input placeholder="Descrição (opcional)" value={descricao} onChange={(e) => setDescricao(e.target.value)} />
        <button className="btn-primario" type="submit" disabled={criar.isPending}>
          {criar.isPending ? 'Criando…' : 'Criar'}
        </button>
      </div>
      {erro && <div className="alerta-erro">{erro}</div>}
    </form>
  );
}

function TarefasPadraoSegmento({ segmentoId, podeGerenciar }: { segmentoId: string; podeGerenciar: boolean }) {
  const qc = useQueryClient();
  const queryKey = ['tarefas-padrao', segmentoId];

  const { data: tarefas, isLoading } = useQuery({
    queryKey,
    queryFn: async () =>
      (await api.get<TarefaPadrao[]>('/tarefas-padrao', { params: { segmentoId } })).data,
  });

  const toggleAtivo = useMutation({
    mutationFn: (t: TarefaPadrao) =>
      api.put(`/tarefas-padrao/${t.id}`, {
        titulo: t.titulo, descricao: t.descricao,
        diaReferencia: t.diaReferencia, periodicidade: t.periodicidade, ativo: !t.ativo,
      }),
    onSuccess: () => qc.invalidateQueries({ queryKey }),
  });

  return (
    <div className="sub-bloco">
      <h3>Tarefas padrão</h3>
      {isLoading && <p>Carregando…</p>}
      {tarefas && tarefas.length > 0 && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Título</th><th>Periodicidade</th><th>Dia ref.</th><th>Status</th>
              {podeGerenciar && <th></th>}
            </tr>
          </thead>
          <tbody>
            {tarefas.map((t) => (
              <tr key={t.id} className={t.ativo ? '' : 'linha-inativa'}>
                <td>{t.titulo}</td>
                <td>{PERIODICIDADE_LABEL[t.periodicidade]}</td>
                <td>{t.diaReferencia ?? '—'}</td>
                <td>
                  <span className={t.ativo ? 'badge-ativo' : 'badge-inativo'}>
                    {t.ativo ? 'Ativa' : 'Inativa'}
                  </span>
                </td>
                {podeGerenciar && (
                  <td>
                    <button className="btn-link" disabled={toggleAtivo.isPending}
                            onClick={() => toggleAtivo.mutate(t)}>
                      {t.ativo ? 'Desativar' : 'Ativar'}
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {tarefas && tarefas.length === 0 && <p>Nenhuma tarefa padrão neste segmento.</p>}

      {podeGerenciar && <FormNovaTarefaPadrao segmentoId={segmentoId} queryKey={queryKey} />}
    </div>
  );
}

function FormNovaTarefaPadrao({ segmentoId, queryKey }: { segmentoId: string; queryKey: unknown[] }) {
  const qc = useQueryClient();
  const [titulo, setTitulo] = useState('');
  const [descricao, setDescricao] = useState('');
  const [periodicidade, setPeriodicidade] = useState<Periodicidade>('MENSAL');
  const [diaReferencia, setDiaReferencia] = useState('');
  const [erro, setErro] = useState('');

  const exigeDia = periodicidade !== 'SOB_DEMANDA';

  const criar = useMutation({
    mutationFn: () =>
      api.post('/tarefas-padrao', {
        segmentoId, titulo, descricao,
        periodicidade,
        diaReferencia: exigeDia ? Number(diaReferencia) : null,
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey });
      setTitulo(''); setDescricao(''); setPeriodicidade('MENSAL'); setDiaReferencia(''); setErro('');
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
      <div className="form-linha">
        <input placeholder="Título" value={titulo} onChange={(e) => setTitulo(e.target.value)} required />
        <input placeholder="Descrição (opcional)" value={descricao} onChange={(e) => setDescricao(e.target.value)} />
        <select value={periodicidade} onChange={(e) => setPeriodicidade(e.target.value as Periodicidade)}>
          <option value="MENSAL">Mensal</option>
          <option value="ANUAL">Anual</option>
          <option value="SOB_DEMANDA">Sob demanda</option>
        </select>
        {exigeDia && (
          <input type="number" min={1} max={periodicidade === 'MENSAL' ? 31 : 365}
                 placeholder={periodicidade === 'MENSAL' ? 'Dia (1-31)' : 'Dia (1-365)'}
                 value={diaReferencia} onChange={(e) => setDiaReferencia(e.target.value)} required />
        )}
        <button className="btn-primario" type="submit" disabled={criar.isPending}>
          {criar.isPending ? 'Adicionando…' : 'Adicionar'}
        </button>
      </div>
      {erro && <div className="alerta-erro">{erro}</div>}
    </form>
  );
}
