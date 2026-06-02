import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api, mensagemErro } from '../lib/api';
import { usePermissao } from '../auth/usePermissao';
import type { Departamento } from '../types';

export function DepartamentosPage() {
  const qc = useQueryClient();
  const { podeGerenciarDepartamentos } = usePermissao();

  const { data: departamentos, isLoading, isError } = useQuery({
    queryKey: ['departamentos'],
    queryFn: async () => (await api.get<Departamento[]>('/departamentos')).data,
  });

  const toggleAtivo = useMutation({
    mutationFn: (d: Departamento) =>
      api.put(`/departamentos/${d.id}`, { nome: d.nome, ativo: !d.ativo }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['departamentos'] }),
  });

  return (
    <div className="page">
      <h1>Departamentos</h1>

      {podeGerenciarDepartamentos && <FormNovoDepartamento />}

      {isLoading && <p>Carregando…</p>}
      {isError && <div className="alerta-erro">Falha ao carregar departamentos.</div>}

      {departamentos && (
        <table className="tabela">
          <thead>
            <tr>
              <th>Nome</th><th>Status</th>
              {podeGerenciarDepartamentos && <th></th>}
            </tr>
          </thead>
          <tbody>
            {departamentos.map((d) => (
              <tr key={d.id} className={d.ativo ? '' : 'linha-inativa'}>
                <td>{d.nome}</td>
                <td>
                  <span className={d.ativo ? 'badge-ativo' : 'badge-inativo'}>
                    {d.ativo ? 'Ativo' : 'Inativo'}
                  </span>
                </td>
                {podeGerenciarDepartamentos && (
                  <td>
                    <button className="btn-link" disabled={toggleAtivo.isPending}
                            onClick={() => toggleAtivo.mutate(d)}>
                      {d.ativo ? 'Desativar' : 'Ativar'}
                    </button>
                  </td>
                )}
              </tr>
            ))}
            {departamentos.length === 0 && (
              <tr><td colSpan={3}>Nenhum departamento cadastrado.</td></tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}

function FormNovoDepartamento() {
  const qc = useQueryClient();
  const [nome, setNome] = useState('');
  const [erro, setErro] = useState('');

  const criar = useMutation({
    mutationFn: () => api.post('/departamentos', { nome }),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['departamentos'] });
      setNome(''); setErro('');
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
      <h2>Novo departamento</h2>
      <div className="form-linha">
        <input placeholder="Nome" value={nome} onChange={(e) => setNome(e.target.value)} required />
        <button className="btn-primario" type="submit" disabled={criar.isPending}>
          {criar.isPending ? 'Criando…' : 'Criar'}
        </button>
      </div>
      {erro && <div className="alerta-erro">{erro}</div>}
    </form>
  );
}
