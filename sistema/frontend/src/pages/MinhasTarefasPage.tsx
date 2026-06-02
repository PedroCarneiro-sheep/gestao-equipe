import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, mensagemErro } from '../lib/api';
import {
  PRIORIDADE_LABEL,
  STATUS_LABEL,
  type Tarefa,
} from '../types';

export function MinhasTarefasPage() {
  const qc = useQueryClient();

  const { data: tarefas, isLoading, isError } = useQuery({
    queryKey: ['tarefas'],
    queryFn: async () => (await api.get<Tarefa[]>('/tarefas')).data,
  });

  const acao = useMutation({
    mutationFn: ({ id, verbo }: { id: string; verbo: 'iniciar' | 'enviar' | 'retomar' }) =>
      api.post(`/tarefas/${id}/${verbo}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['tarefas'] }),
    onError: (err) => alert(mensagemErro(err)),
  });

  return (
    <div className="page">
      <h1>Minhas tarefas</h1>

      {isLoading && <p>Carregando…</p>}
      {isError && <div className="alerta-erro">Falha ao carregar tarefas.</div>}

      {tarefas && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Título</th><th>Segmento</th><th>Prioridade</th><th>Prazo</th>
              <th>Status</th><th>Ação</th>
            </tr>
          </thead>
          <tbody>
            {tarefas.map((t) => {
              const ultimaReprova = [...t.historico].reverse().find((h) => h.acao === 'REPROVADA');
              return (
                <tr key={t.id} className={t.status === 'CONCLUIDA' ? 'linha-inativa' : ''}>
                  <td>
                    {t.titulo}
                    {t.status === 'REPROVADA' && ultimaReprova?.comentario && (
                      <div className="motivo-reprova">Reprovada: {ultimaReprova.comentario}</div>
                    )}
                  </td>
                  <td>{t.segmentoNome ?? '—'}</td>
                  <td>{PRIORIDADE_LABEL[t.prioridade]}</td>
                  <td>
                    {t.prazo}
                    {t.atrasada && <span className="badge-atrasada">Atrasada</span>}
                  </td>
                  <td><BadgeStatus status={t.status} /></td>
                  <td>
                    {t.status === 'PENDENTE' && (
                      <button className="btn-primario btn-mini" disabled={acao.isPending}
                              onClick={() => acao.mutate({ id: t.id, verbo: 'iniciar' })}>Iniciar</button>
                    )}
                    {t.status === 'EM_ANDAMENTO' && (
                      <button className="btn-primario btn-mini" disabled={acao.isPending}
                              onClick={() => acao.mutate({ id: t.id, verbo: 'enviar' })}>Enviar p/ aprovação</button>
                    )}
                    {t.status === 'REPROVADA' && (
                      <button className="btn-primario btn-mini" disabled={acao.isPending}
                              onClick={() => acao.mutate({ id: t.id, verbo: 'retomar' })}>Retomar</button>
                    )}
                    {t.status === 'AGUARDANDO_APROVACAO' && <span className="nota">aguardando líder</span>}
                    {t.status === 'CONCLUIDA' && <span className="nota">—</span>}
                  </td>
                </tr>
              );
            })}
            {tarefas.length === 0 && <tr><td colSpan={6}>Nenhuma tarefa atribuída a você.</td></tr>}
          </tbody>
        </table>
      )}
    </div>
  );
}

export function BadgeStatus({ status }: { status: Tarefa['status'] }) {
  const cls = {
    PENDENTE: 'st-pendente',
    EM_ANDAMENTO: 'st-andamento',
    AGUARDANDO_APROVACAO: 'st-aguardando',
    REPROVADA: 'st-reprovada',
    CONCLUIDA: 'st-concluida',
  }[status];
  return <span className={`badge-status ${cls}`}>{STATUS_LABEL[status]}</span>;
}
