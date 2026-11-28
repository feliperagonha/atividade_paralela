# Programação Paralela e Distribuída em Java

Neste repositório, usamos a ordenação de vetores para aprender a dividir trabalho entre threads e entre computadores. Vamos praticar como executar tarefas ao mesmo tempo, esperar que elas terminem e trocar mensagens entre um cliente e seus servidores.

## Atividade 1 — Ordenação paralela

O programa divide um vetor em partes e usa várias threads para ordená-las na mesma máquina. Depois, combina as partes ordenadas até formar o vetor final. A pasta também tem uma versão sequencial para comparação.

[Código da atividade 1](atividade1/)

## Atividade 2 — Ordenação distribuída

A ideia é distribuir as partes do vetor entre vários servidores. Cada servidor usa threads para ordenar a parte que recebe e responde ao cliente com o resultado quando solicitado.

O código final está em duas pastas, uma para cada programa:

- [`atividade2/Servidor`](atividade2/Servidor/): a `main` inicia a `AceitadoraDeConexao` e espera o comando `DESATIVAR`. A aceitadora inicia uma `SupervisoraDeConexao` por cliente e espera ela terminar (`join`), então atende um cliente por vez. A supervisora ordena com as threads da atividade 1 e responde às mensagens abaixo.
- [`atividade2/Cliente`](atividade2/Cliente/): pergunta o tamanho do vetor e se ele será digitado ou gerado, conecta-se aos servidores passados em `args`, divide o vetor em partes proporcionais aos processadores de cada servidor e manda todos ordenarem ao mesmo tempo. Depois pede aos servidores que juntem as partes, em rodadas paralelas, até sobrar o vetor final.

| Cliente envia | Servidor responde |
| --- | --- |
| `PedidoDeCapacidade` | `Capacidade` (processadores da máquina) |
| `PedidoDeOrdenacao` | `OrdenacaoPronta` |
| `PedidoDeMergeamento` | `MergeamentoPronto` |
| `PedidoDeResultado` | `Resultado` (o vetor resultante) |
| `PedidoParaSair` | encerra o atendimento e passa ao próximo cliente |

Se o servidor for desativado, ele envia `ComunicadoDeDesligamento` e o cliente encerra.

### Como executar

Em cada máquina servidora (a porta padrão é 3000):

```
cd atividade2/Servidor
javac *.java
java Servidor 3000
```

Na máquina cliente, informe os servidores como `IP:PORTA` (sem porta, usa 3000):

```
cd atividade2/Cliente
javac *.java
java Cliente 192.168.0.10:3000 192.168.0.11:3000 192.168.0.12
```

A base é o modelo Cliente/Servidor do professor (a calculadora): `Parceiro`, `Teclado`, `AceitadoraDeConexao`, `SupervisoraDeConexao` e `TratadoraDeComunicadoDeDesligamento` mantêm a estrutura original, e as operações da calculadora foram trocadas pela ordenação. As classes de mensagem, `Parceiro` e `Teclado` são iguais nas duas pastas. Ao alterar uma delas, copie para a outra. Os arquivos `.java` soltos em `atividade2/` são versões anteriores e não fazem parte da entrega.

[Código da atividade 2](atividade2/) · [Enunciado](enunciado_atividade.jpeg)
