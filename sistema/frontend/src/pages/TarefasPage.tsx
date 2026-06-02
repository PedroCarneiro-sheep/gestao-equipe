import { useState, type FormEvent, type ReactNode } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, mensagemErro } from '../lib/api';
import { usePermissao } from '../auth/usePermissao';
import { BadgeStatus } from './MinhasTarefasPage';
import {
  ACAO_LABEL,
  PRIORIDADE_LABEL,
  RECORRENCIA_LABEL,
  STATUS_LABEL,
  type Equipe,
  type Prioridade,
  type Recorrencia,
  type SegmentoServico,
  type StatusTarefa,
  type Tarefa,
  type Usuario,
} from '../types';

const STATUS_VALUES: StatusTarefa[] = [
  'PENDENTE', 'EM_ANDAMENTO', 'AGUARDANDO_APROVACAO', 'REPROVADA', 'CONCLUIDA',
];

export function TarefasPage() {
  const { podeCriarTarefas, podeAtribuirResponsaveis, podeGerirTarefas, isAdmin } = usePermissao();
  const qc = useQueryClient();
  const [filtroStatus, setFiltroStatus] = useState<StatusTarefa | ''>('');
  const [aberta, setAberta] = useState<string | null>(null);

  const { data: tarefas, isLoading, isError } = useQuery({
    queryKey: ['tarefas', filtroStatus || 'TODAS'],
    queryFn: async () =>
      (await api.get<Tarefa[]>('/tarefas', { params: filtroStatus ? { status: filtroStatus } : {} })).data,
  });

  return (
    <div className="page">
      <h1>Tarefas</h1>

      {isAdmin && <JobsAdmin />}
      {podeCriarTarefas && <FormNovaTarefa />}

      <div className="form-linha" style={{ margin: '0 0 1rem' }}>
        <label>Filtrar status:&nbsp;</label>
        <select value={filtroStatus} onChange={(e) => setFiltroStatus(e.target.value as StatusTarefa | '')}>
          <option value="">Todas</option>
          {STATUS_VALUES.map((s) => <option key={s} value={s}>{STATUS_LABEL[s]}</option>)}
        </select>
      </div>

      {isLoading && <p>Carregando…</p>}
      {isError && <div className="alerta-erro">Falha ao carregar tarefas.</div>}

      {tarefas && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Título</th><th>Equipe</th><th>Segmento</th><th>Responsáveis</th>
              <th>Prioridade</th><th>Prazo</th><th>Status</th><th></th>
            </tr>
          </thead>
          <tbody>
            {tarefas.map((t) => (
              <Linhas key={t.id}>
                <tr>
                  <td>{t.titulo}</td>
                  <td>{t.equipeNome ?? '—'}</td>
                  <td>{t.segmentoNome ?? '—'}</td>
                  <td>{t.responsaveis.map((r) => r.nome).join(', ') || <em className="nota">sem responsáveis</em>}</td>
                  <td>{PRIORIDADE_LABEL[t.prioridade]}</td>
                  <td>{t.prazo}{t.atrasada && <span className="badge-atrasada">Atrasada</span>}</td>
                  <td><BadgeStatus status={t.status} /></td>
                  <td>
                    <button className="btn-link" onClick={() => setAberta(aberta === t.id ? null : t.id)}>
                      {aberta === t.id ? 'Fechar' : 'Detalhes'}
                    </button>
                  </td>
                </tr>
                {aberta === t.id && (
                  <tr>
                    <td colSpan={8}>
                      <DetalheTarefa tarefa={t} podeAtribuir={podeAtribuirResponsaveis}
                                     podeEditar={podeGerirTarefas}
                                     onMutado={() => qc.invalidateQueries({ queryKey: ['tarefas'] })} />
                    </td>
                  </tr>
                )}
              </Linhas>
            ))}
            {tarefas.length === 0 && <tr><td colSpan={8}>Nenhuma tarefa.</td></tr>}
          </tbody>
        </table>
      )}
    </div>
  );
}

function Linhas({ children }: { children: ReactNode }) {
  return <>{children}</>;
}

function FormNovaTarefa() {
  const qc = useQueryClient();
  const { podeAtribuirResponsaveis } = usePermissao();
  const [titulo, setTitulo] = useState('');
  const [descricao, setDescricao] = useState('');
  const [equipeId, setEquipeId] = useState('');
  const [segmentoId, setSegmentoId] = useState('');
  const [prioridade, setPrioridade] = useState<Prioridade>('MEDIA');
  const [prazo, setPrazo] = useState('');
  const [recorrencia, setRecorrencia] = useState<Recorrencia>('UNICA');
  const [responsavelIds, setResponsavelIds] = useState<string[]>([]);
  const [erro, setErro] = useState('');

  const { data: equipes } = useQuery({
    queryKey: ['equipes'],
    queryFn: async () => (await api.get<Equipe[]>('/equipes')).data,
  });
  const { data: segmentos } = useQuery({
    queryKey: ['segmentos'],
    queryFn: async () => (await api.get<SegmentoServico[]>('/segmentos-servico')).data,
  });
  const { data: usuarios } = useQuery({
    queryKey: ['usuarios'],
    queryFn: async () => (await api.get<Usuario[]>('/usuarios')).data,
    enabled: podeAtribuirResponsaveis,
  });

  const equipesAtivas = (equipes ?? []).filter((e) => e.ativo);
  const segmentosAtivos = (segmentos ?? []).filter((s) => s.ativo);
  const membrosDaEquipe = (usuarios ?? []).filter(
    (u) => u.nivel === 'MEMBRO' && u.ativo && u.equipeId === equipeId,
  );

  const criar = useMutation({
    mutationFn: () =>
      api.post('/tarefas', {
        titulo, descricao, equipeId, segmentoId, prioridade, prazo, recorrencia,
        responsavelIds: podeAtribuirResponsaveis ? responsavelIds : [],
      }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['tarefas'] });
      setTitulo(''); setDescricao(''); setSegmentoId(''); setPrioridade('MEDIA');
      setPrazo(''); setRecorrencia('UNICA'); setResponsavelIds([]); setErro('');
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
      <h2>Nova tarefa</h2>
      <div className="form-linha">
        <input placeholder="Título" value={titulo} onChange={(e) => setTitulo(e.target.value)} required />
        <select value={equipeId} onChange={(e) => { setEquipeId(e.target.value); setResponsavelIds([]); }} required>
          <option value="">Equipe…</option>
          {equipesAtivas.map((e) => <option key={e.id} value={e.id}>{e.nome}</option>)}
        </select>
        <select value={segmentoId} onChange={(e) => setSegmentoId(e.target.value)} required>
          <option value="">Segmento…</option>
          {segmentosAtivos.map((s) => <option key={s.id} value={s.id}>{s.nome}</option>)}
        </select>
        <select value={prioridade} onChange={(e) => setPrioridade(e.target.value as Prioridade)}>
          <option value="ALTA">Alta</option>
          <option value="MEDIA">Média</option>
          <option value="BAIXA">Baixa</option>
        </select>
        <input type="date" value={prazo} onChange={(e) => setPrazo(e.target.value)} required />
        <select value={recorrencia} onChange={(e) => setRecorrencia(e.target.value as Recorrencia)}>
          <option value="UNICA">Única</option>
          <option value="MENSAL">Mensal</option>
          <option value="ANUAL">Anual</option>
        </select>
      </div>
      <div className="form-linha">
        <input placeholder="Descrição (opcional)" value={descricao} onChange={(e) => setDescricao(e.target.value)} />
      </div>

      {podeAtribuirResponsaveis ? (
        <div className="form-linha">
          {!equipeId && <span className="nota">Escolha a equipe para listar os membros.</span>}
          {equipeId && membrosDaEquipe.length === 0 && <span className="nota">Equipe sem membros — atribua depois.</span>}
          {membrosDaEquipe.map((m) => (
            <label key={m.id} className="check-membro">
              <input type="checkbox" checked={responsavelIds.includes(m.id)}
                     onChange={(e) => setResponsavelIds((prev) =>
                       e.target.checked ? [...prev, m.id] : prev.filter((id) => id !== m.id))} />
              {m.nome}
            </label>
          ))}
        </div>
      ) : (
        <small>Demanda macro: o líder da equipe atribuirá os responsáveis.</small>
      )}

      <div className="form-linha">
        <button className="btn-primario" type="submit" disabled={criar.isPending}>
          {criar.isPending ? 'Criando…' : 'Criar tarefa'}
        </button>
      </div>
      {erro && <div className="alerta-erro">{erro}</div>}
    </form>
  );
}

function DetalheTarefa({ tarefa, podeAtribuir, podeEditar, onMutado }: {
  tarefa: Tarefa; podeAtribuir: boolean; podeEditar: boolean; onMutado: () => void;
}) {
  const [editando, setEditando] = useState(false);
  return (
    <div className="sub-bloco">
      {tarefa.descricao && <p><strong>Descrição:</strong> {tarefa.descricao}</p>}
      <p>
        <strong>Recorrência:</strong> {RECORRENCIA_LABEL[tarefa.recorrencia]} ·{' '}
        <strong>Criada por:</strong> {tarefa.criadaPorNome ?? '—'}
        {podeEditar && tarefa.status !== 'CONCLUIDA' && (
          <button className="btn-link" onClick={() => setEditando((v) => !v)}>
            {editando ? 'cancelar edição' : 'editar'}
          </button>
        )}
      </p>

      {editando && (
        <FormEditarTarefa tarefa={tarefa} onMutado={() => { setEditando(false); onMutado(); }} />
      )}

      {podeAtribuir && tarefa.status !== 'CONCLUIDA' && (
        <EditorResponsaveis tarefa={tarefa} onMutado={onMutado} />
      )}

      <h3>Histórico</h3>
      {tarefa.historico.length === 0 && <p className="nota">Sem histórico de aprovação ainda.</p>}
      {tarefa.historico.length > 0 && (
        <ul className="lista-simples">
          {tarefa.historico.map((h) => (
            <li key={h.id}>
              <strong>{ACAO_LABEL[h.acao]}</strong> — {h.atorNome ?? '—'}
              {h.comentario && <> · “{h.comentario}”</>}
              <small>{new Date(h.criadoEm).toLocaleString('pt-BR')}</small>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function EditorResponsaveis({ tarefa, onMutado }: { tarefa: Tarefa; onMutado: () => void }) {
  const [sel, setSel] = useState<string[]>(tarefa.responsaveis.map((r) => r.id));
  const [erro, setErro] = useState('');

  const { data: usuarios } = useQuery({
    queryKey: ['usuarios'],
    queryFn: async () => (await api.get<Usuario[]>('/usuarios')).data,
  });
  const membros = (usuarios ?? []).filter(
    (u) => u.nivel === 'MEMBRO' && u.ativo && u.equipeId === tarefa.equipeId,
  );

  const salvar = useMutation({
    mutationFn: () => api.put(`/tarefas/${tarefa.id}/responsaveis`, { responsavelIds: sel }),
    onSuccess: () => { setErro(''); onMutado(); },
    onError: (err) => setErro(mensagemErro(err)),
  });

  return (
    <div className="bloco-responsaveis">
      <h3>Responsáveis</h3>
      {membros.length === 0 && <p className="nota">A equipe não tem membros. Aloque membros na tela de Equipes.</p>}
      <div className="form-linha">
        {membros.map((m) => (
          <label key={m.id} className="check-membro">
            <input type="checkbox" checked={sel.includes(m.id)}
                   onChange={(e) => setSel((prev) =>
                     e.target.checked ? [...prev, m.id] : prev.filter((id) => id !== m.id))} />
            {m.nome}
          </label>
        ))}
      </div>
      <button className="btn-primario btn-mini" disabled={salvar.isPending} onClick={() => salvar.mutate()}>
        {salvar.isPending ? 'Salvando…' : 'Salvar responsáveis'}
      </button>
      {erro && <div className="alerta-erro">{erro}</div>}
    </div>
  );
}

function FormEditarTarefa({ tarefa, onMutado }: { tarefa: Tarefa; onMutado: () => void }) {
  const [titulo, setTitulo] = useState(tarefa.titulo);
  const [descricao, setDescricao] = useState(tarefa.descricao ?? '');
  const [segmentoId, setSegmentoId] = useState(tarefa.segmentoId);
  const [prioridade, setPrioridade] = useState<Prioridade>(tarefa.prioridade);
  const [prazo, setPrazo] = useState(tarefa.prazo);
  const [recorrencia, setRecorrencia] = useState<Recorrencia>(tarefa.recorrencia);
  const [observacoes, setObservacoes] = useState(tarefa.observacoes ?? '');
  const [erro, setErro] = useState('');

  const { data: segmentos } = useQuery({
    queryKey: ['segmentos'],
    queryFn: async () => (await api.get<SegmentoServico[]>('/segmentos-servico')).data,
  });

  const salvar = useMutation({
    mutationFn: () =>
      api.put(`/tarefas/${tarefa.id}`, { titulo, descricao, segmentoId, prioridade, prazo, recorrencia, observacoes }),
    onSuccess: () => { setErro(''); onMutado(); },
    onError: (err) => setErro(mensagemErro(err)),
  });

  return (
    <div className="bloco-responsaveis">
      <h3>Editar tarefa</h3>
      <div className="form-linha">
        <input placeholder="Título" value={titulo} onChange={(e) => setTitulo(e.target.value)} />
        <select value={segmentoId} onChange={(e) => setSegmentoId(e.target.value)}>
          {(segmentos ?? []).filter((s) => s.ativo || s.id === tarefa.segmentoId)
            .map((s) => <option key={s.id} value={s.id}>{s.nome}</option>)}
        </select>
        <select value={prioridade} onChange={(e) => setPrioridade(e.target.value as Prioridade)}>
          <option value="ALTA">Alta</option>
          <option value="MEDIA">Média</option>
          <option value="BAIXA">Baixa</option>
        </select>
        <input type="date" value={prazo} onChange={(e) => setPrazo(e.target.value)} />
        <select value={recorrencia} onChange={(e) => setRecorrencia(e.target.value as Recorrencia)}>
          <option value="UNICA">Única</option>
          <option value="MENSAL">Mensal</option>
          <option value="ANUAL">Anual</option>
        </select>
      </div>
      <div className="form-linha">
        <input placeholder="Descrição" value={descricao} onChange={(e) => setDescricao(e.target.value)} />
        <input placeholder="Observações" value={observacoes} onChange={(e) => setObservacoes(e.target.value)} />
      </div>
      <button className="btn-primario btn-mini" disabled={salvar.isPending} onClick={() => salvar.mutate()}>
        {salvar.isPending ? 'Salvando…' : 'Salvar tarefa'}
      </button>
      {erro && <div className="alerta-erro">{erro}</div>}
    </div>
  );
}

function JobsAdmin() {
  const qc = useQueryClient();
  const [msg, setMsg] = useState('');

  const rodar = useMutation({
    mutationFn: (job: string) => api.post(`/admin/jobs/${job}`),
    onSuccess: (resp) => {
      const d = resp.data as { job: string; quantidade: number };
      setMsg(`Job "${d.job}": ${d.quantidade} registro(s) afetado(s).`);
      qc.invalidateQueries({ queryKey: ['tarefas'] });
    },
    onError: (err) => setMsg(mensagemErro(err)),
  });

  return (
    <div className="form-inline">
      <h2>Jobs (admin)</h2>
      <div className="form-linha">
        <button className="btn-secundario btn-mini" disabled={rodar.isPending}
                onClick={() => rodar.mutate('gerar-recorrentes')}>Gerar recorrentes</button>
        <button className="btn-secundario btn-mini" disabled={rodar.isPending}
                onClick={() => rodar.mutate('marcar-atrasadas')}>Marcar atrasadas</button>
        <button className="btn-secundario btn-mini" disabled={rodar.isPending}
                onClick={() => rodar.mutate('verificar-prazo-proximo')}>Verificar prazo próximo</button>
      </div>
      {msg && <small className="nota">{msg}</small>}
    </div>
  );
}
