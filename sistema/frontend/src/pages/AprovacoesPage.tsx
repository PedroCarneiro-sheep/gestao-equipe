import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, mensagemErro } from '../lib/api';
import { PRIORIDADE_LABEL, type Tarefa } from '../types';

export function AprovacoesPage() {
  const qc = useQueryClient();
  const [reprovando, setReprovando] = useState<Tarefa | null>(null);

  const { data: tarefas, isLoading, isError } = useQuery({
    queryKey: ['tarefas', 'AGUARDANDO_APROVACAO'],
    queryFn: async () =>
      (await api.get<Tarefa[]>('/tarefas', { params: { status: 'AGUARDANDO_APROVACAO' } })).data,
  });

  const invalidar = () => {
    qc.invalidateQueries({ queryKey: ['tarefas'] });
  };

  const aprovar = useMutation({
    mutationFn: (id: string) => api.post(`/tarefas/${id}/aprovar`),
    onSuccess: invalidar,
    onError: (err) => alert(mensagemErro(err)),
  });

  return (
    <div className="page">
      <h1>Fila de aprovação</h1>

      {isLoading && <p>Carregando…</p>}
      {isError && <div className="alerta-erro">Falha ao carregar a fila.</div>}

      {tarefas && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Título</th><th>Equipe</th><th>Responsáveis</th><th>Prioridade</th>
              <th>Prazo</th><th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {tarefas.map((t) => (
              <tr key={t.id}>
                <td>{t.titulo}</td>
                <td>{t.equipeNome ?? '—'}</td>
                <td>{t.responsaveis.map((r) => r.nome).join(', ') || '—'}</td>
                <td>{PRIORIDADE_LABEL[t.prioridade]}</td>
                <td>{t.prazo}{t.atrasada && <span className="badge-atrasada">Atrasada</span>}</td>
                <td>
                  <button className="btn-primario btn-mini" disabled={aprovar.isPending}
                          onClick={() => aprovar.mutate(t.id)}>Aprovar</button>
                  <button className="btn-secundario btn-mini" onClick={() => setReprovando(t)}>Reprovar</button>
                </td>
              </tr>
            ))}
            {tarefas.length === 0 && <tr><td colSpan={6}>Nenhuma tarefa aguardando aprovação.</td></tr>}
          </tbody>
        </table>
      )}

      {reprovando && (
        <ModalReprovar tarefa={reprovando} onClose={() => setReprovando(null)} onDone={() => { setReprovando(null); invalidar(); }} />
      )}
    </div>
  );
}

function ModalReprovar({ tarefa, onClose, onDone }: { tarefa: Tarefa; onClose: () => void; onDone: () => void }) {
  const [comentario, setComentario] = useState('');
  const [erro, setErro] = useState('');

  const reprovar = useMutation({
    mutationFn: () => api.post(`/tarefas/${tarefa.id}/reprovar`, { comentario }),
    onSuccess: onDone,
    onError: (err) => setErro(mensagemErro(err)),
  });

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <h2>Reprovar “{tarefa.titulo}”</h2>
        <p className="nota">O comentário é obrigatório e ficará no histórico da tarefa.</p>
        <textarea rows={4} placeholder="Motivo da reprovação" value={comentario}
                  onChange={(e) => setComentario(e.target.value)} />
        {erro && <div className="alerta-erro">{erro}</div>}
        <div className="modal-acoes">
          <button className="btn-secundario" onClick={onClose}>Cancelar</button>
          <button className="btn-primario" disabled={!comentario.trim() || reprovar.isPending}
                  onClick={() => { setErro(''); reprovar.mutate(); }}>
            {reprovar.isPending ? 'Reprovando…' : 'Reprovar'}
          </button>
        </div>
      </div>
    </div>
  );
}
