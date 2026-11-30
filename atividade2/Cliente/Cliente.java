import java.net.*;
import java.io.*;
import java.util.*;

// Uso: java Cliente HOST[:PORTA] [HOST[:PORTA] ...]
// ex.: java Cliente 192.168.0.10:3000 192.168.0.11:3000 192.168.0.12
public class Cliente
{
    public static final String HOST_PADRAO  = "localhost";
    public static final int    PORTA_PADRAO = 3000;

    public static void main (String[] args)
    {
        ArrayList<InetSocketAddress> enderecos = null;
        try
        {
            enderecos = Cliente.lerEnderecos (args);
        }
        catch (Exception erro)
        {
            System.err.println (erro.getMessage());
            System.err.println ("Uso esperado: java Cliente HOST[:PORTA] [HOST[:PORTA] ...]\n");
            return;
        }

        System.out.println ("Atividade 2 - Ordenacao paralela e distribuida\n");

        // (veio do programa da atividade 1) tamanho do vetor e preenchimento
        byte[] vetor = Cliente.lerVetor ();

        // conexao com cada servidor informado em args
        ArrayList<Parceiro> servidores    = new ArrayList<Parceiro> ();
        ArrayList<String>   nomes         = new ArrayList<String>   ();
        ArrayList<Integer>  processadores = new ArrayList<Integer>  ();

        for (InetSocketAddress endereco : enderecos)
        {
            String nome = endereco.getHostString()+":"+endereco.getPort();
            System.out.println ("Conectando a "+nome+" (se estiver atendendo outro cliente, aguarde)...");

            Parceiro servidor = Cliente.conectar (endereco);
            if (servidor==null)
            {
                System.err.println ("Nao foi possivel conectar a "+nome+"; servidor ignorado.\n");
                continue;
            }

            TratadoraDeComunicadoDeDesligamento tratadoraDeComunicadoDeDesligamento = null;
            try
            {
                tratadoraDeComunicadoDeDesligamento = new TratadoraDeComunicadoDeDesligamento (servidor);
            }
            catch (Exception erro)
            {} // sei que servidor foi instanciado

            tratadoraDeComunicadoDeDesligamento.start();

            try
            {
                servidor.receba (new PedidoDeCapacidade ());
                Comunicado comunicado = null;
                do
                {
                    comunicado = (Comunicado)servidor.espie ();
                }
                while (!(comunicado instanceof Capacidade));
                Capacidade capacidade = (Capacidade)servidor.envie ();

                servidores   .add (servidor);
                nomes        .add (nome);
                processadores.add (capacidade.getQuantidadeDeProcessadores());
                System.out.println ("  conectado: "+capacidade+" processadores");
            }
            catch (Exception erro)
            {
                System.err.println ("Erro de comunicacao com "+nome+"; servidor ignorado.\n");
            }
        }

        if (servidores.isEmpty())
        {
            System.err.println ("Nenhum servidor disponivel!\n");
            System.exit(0);
        }

        byte[] vetorOrdenado = null;
        long   tempoOrdenacao=0, tempoMergeamento=0;
        int[]  tamanhos = Cliente.calcularTamanhos (vetor.length, processadores);
        String divisao  = Cliente.descreverDivisao (nomes, processadores, tamanhos);

        System.out.println ("\n=== DIVISAO PROPORCIONAL AO PODER COMPUTACIONAL ===");
        System.out.print   (divisao);

        try
        {
            long inicio = System.currentTimeMillis();

            System.out.println ("\n=== ORDENACAO NOS SERVIDORES ===");
            byte[][] partes = Cliente.ordenarPartes (vetor, servidores, tamanhos);
            tempoOrdenacao  = System.currentTimeMillis() - inicio;

            inicio        = System.currentTimeMillis();
            vetorOrdenado = Cliente.juntarPartes (partes, servidores, processadores);
            tempoMergeamento = System.currentTimeMillis() - inicio;
        }
        catch (Exception erro)
        {
            System.err.println ("Erro na ordenacao distribuida: "+erro.getMessage()+"\n");
            Cliente.encerrar (servidores);
            System.exit(0);
        }

        System.out.println ("\n=== FIM DA ORDENACAO ===");
        if (vetorOrdenado.length==vetor.length && Cliente.estaOrdenado (vetorOrdenado))
            System.out.println ("Verificacao: vetor ordenado corretamente.");
        else
            System.out.println ("Verificacao: o vetor recebido possui erro!");

        char opcao=' ';
        do
        {
            System.out.println ();
            System.out.println ("1 - Imprimir todo o vetor");
            System.out.println ("2 - Imprimir uma parte do vetor");
            System.out.println ("3 - Mostrar os tempos de ordenacao");
            System.out.println ("4 - Mostrar a divisao entre os servidores");
            System.out.print   ("Sua opcao (1, 2, 3, 4, [T]erminar)? ");

            try
            {
                opcao = Character.toUpperCase(Teclado.getUmChar());
            }
            catch (Exception erro)
            {
                System.err.println ("Opcao invalida!\n");
                continue;
            }

            if ("1234T".indexOf(opcao)==-1)
            {
                System.err.println ("Opcao invalida!\n");
                continue;
            }

            if (opcao=='1')
                Cliente.imprimirVetor (vetorOrdenado, 0, vetorOrdenado.length-1);
            else if (opcao=='2')
            {
                int inicio = Cliente.lerInteiro ("Posicao inicial? ");
                int fim    = Cliente.lerInteiro ("Posicao final? ");

                if (inicio<0 || fim>=vetorOrdenado.length || inicio>fim)
                    System.err.println ("Intervalo invalido! As posicoes vao de 0 ate "+(vetorOrdenado.length-1)+".\n");
                else
                    Cliente.imprimirVetor (vetorOrdenado, inicio, fim);
            }
            else if (opcao=='3')
            {
                System.out.println ("Ordenacao das partes nos servidores: "+tempoOrdenacao  +" ms");
                System.out.println ("Mergeamento das partes             : "+tempoMergeamento+" ms");
                System.out.println ("Total (inclui o trafego na rede)   : "+(tempoOrdenacao+tempoMergeamento)+" ms");
            }
            else if (opcao=='4')
                System.out.print (divisao);
        }
        while (opcao != 'T');

        Cliente.encerrar (servidores);

        System.out.println ("Obrigado por usar este programa!");
        System.exit(0);
    }

    // Aceita "host", "host:porta" ou nada (localhost:3000), sem repetir servidor:
    // como cada servidor atende um cliente por vez, a segunda conexao com o
    // mesmo servidor esperaria a primeira para sempre.
    private static ArrayList<InetSocketAddress> lerEnderecos (String[] args) throws Exception
    {
        if (args.length==0)
            args = new String[] {Cliente.HOST_PADRAO+":"+Cliente.PORTA_PADRAO};

        ArrayList<InetSocketAddress> enderecos = new ArrayList<InetSocketAddress> ();

        for (String arg : args)
        {
            String host  = arg;
            int    porta = Cliente.PORTA_PADRAO;

            int doisPontos = arg.lastIndexOf(':');
            if (doisPontos!=-1)
            {
                host = arg.substring (0, doisPontos);
                try
                {
                    porta = Integer.parseInt (arg.substring (doisPontos+1));
                }
                catch (NumberFormatException erro)
                {
                    throw new Exception ("Porta invalida em \""+arg+"\"!");
                }
            }

            if (host.isEmpty() || porta<1 || porta>65535)
                throw new Exception ("Endereco invalido: \""+arg+"\"!");

            InetSocketAddress endereco = new InetSocketAddress (host, porta);
            if (enderecos.contains (endereco))
                System.err.println ("Servidor "+arg+" repetido; sera usado uma vez so.");
            else
                enderecos.add (endereco);
        }

        return enderecos;
    }

    private static byte[] lerVetor ()
    {
        int tamanho;
        do
        {
            tamanho = Cliente.lerInteiro ("Quantos elementos deseja no vetor? ");
            if (tamanho<=0)
                System.err.println ("O valor deve ser maior que zero!\n");
        }
        while (tamanho<=0);

        byte[] vetor = new byte [tamanho];

        int opcao;
        do
        {
            opcao = Cliente.lerInteiro ("1 - Digitar os elementos; 2 - Gerar aleatoriamente: ");
        }
        while (opcao!=1 && opcao!=2);

        if (opcao==1)
        {
            for (int i=0; i<vetor.length; i++)
            {
                int valor;
                do
                {
                    valor = Cliente.lerInteiro ("vetor["+i+"] = ");
                    if (valor<-128 || valor>127)
                        System.err.println ("Digite um valor entre -128 e 127!\n");
                }
                while (valor<-128 || valor>127);

                vetor[i] = (byte)valor;
            }
        }
        else
        {
            new Random().nextBytes (vetor); // valores entre -128 e 127
            System.out.println ("Vetor gerado aleatoriamente.");
        }

        return vetor;
    }

    // Mesmos passos de conexao do programa do professor; null se falhar
    private static Parceiro conectar (InetSocketAddress endereco)
    {
        Socket conexao=null;
        try
        {
            conexao = new Socket ();
            conexao.connect (endereco, 5000); // espera ate 5s pela conexao
        }
        catch (Exception erro)
        {
            return null;
        }

        ObjectOutputStream transmissor=null;
        try
        {
            transmissor =
            new ObjectOutputStream(
            conexao.getOutputStream());
        }
        catch (Exception erro)
        {
            return null;
        }

        ObjectInputStream receptor=null;
        try
        {
            receptor =
            new ObjectInputStream(
            conexao.getInputStream());
        }
        catch (Exception erro)
        {
            return null;
        }

        Parceiro servidor=null;
        try
        {
            servidor =
            new Parceiro (conexao, receptor, transmissor);
        }
        catch (Exception erro)
        {
            return null;
        }

        return servidor;
    }

    // Partes proporcionais aos processadores de cada servidor. A soma acumulada
    // garante que as partes somem exatamente o tamanho do vetor; arredondando
    // para cima, a sobra da divisao fica com os primeiros servidores.
    private static int[] calcularTamanhos (int total, ArrayList<Integer> processadores)
    {
        long pesoTotal = 0;
        for (int quantidade : processadores)
            pesoTotal += quantidade;

        int[] tamanhos  = new int [processadores.size()];
        long  acumulado = 0;
        int   inicio    = 0;

        for (int i=0; i<tamanhos.length; i++)
        {
            acumulado  += processadores.get(i);
            int fim     = (int)((total*acumulado + pesoTotal-1) / pesoTotal);
            tamanhos[i] = fim - inicio;
            inicio      = fim;
        }

        return tamanhos;
    }

    // Cada servidor ordena sua parte; todos trabalham ao mesmo tempo
    private static byte[][] ordenarPartes
    (byte[] vetor, ArrayList<Parceiro> servidores, int[] tamanhos) throws Exception
    {
        ArrayList<OrdenadoraRemota> ordenadoras = new ArrayList<OrdenadoraRemota> ();
        int posicao = 0;

        for (int i=0; i<servidores.size(); i++)
        {
            if (tamanhos[i]==0)
                continue; // vetor pequeno demais para dar algo a este servidor

            byte[] parte = Arrays.copyOfRange (vetor, posicao, posicao+tamanhos[i]);
            posicao += tamanhos[i];

            OrdenadoraRemota ordenadora = new OrdenadoraRemota (servidores.get(i), parte);
            ordenadora.setName ("OrdenadoraRemota-"+(i+1));
            ordenadoras.add (ordenadora);
        }

        for (OrdenadoraRemota ordenadora : ordenadoras)
            ordenadora.start ();

        byte[][] partes = new byte [ordenadoras.size()][];
        for (int i=0; i<partes.length; i++)
        {
            ordenadoras.get(i).join ();
            partes[i] = ordenadoras.get(i).getResultado ();
        }

        return partes;
    }

    // Junta as partes em rodadas, como na atividade 1, mas cada juncao e feita
    // por um servidor; os mais potentes recebem as juncoes primeiro
    private static byte[] juntarPartes
    (byte[][] partes, ArrayList<Parceiro> servidores, ArrayList<Integer> processadores)
    throws Exception
    {
        Integer[] maisPotentesPrimeiro = new Integer [servidores.size()]; // indices dos servidores
        for (int i=0; i<maisPotentesPrimeiro.length; i++)
            maisPotentesPrimeiro[i] = i;
        Arrays.sort (maisPotentesPrimeiro, (a, b) -> processadores.get(b) - processadores.get(a));

        int rodada = 1;
        while (partes.length > 1)
        {
            System.out.println ("\n=== RODADA "+rodada+" DE MERGEAMENTO ===");

            // ha no maximo uma juncao por servidor em cada rodada
            MisturadoraRemota[] misturadoras = new MisturadoraRemota [partes.length/2];
            for (int i=0; i<misturadoras.length; i++)
            {
                int indiceServidor = i % servidores.size();
                misturadoras[i] = new MisturadoraRemota (servidores.get (maisPotentesPrimeiro[indiceServidor]),
                                                         partes[2*i], partes[2*i+1]);
                misturadoras[i].setName ("MisturadoraRemota-"+rodada+"-"+(i+1));
                misturadoras[i].start ();
            }

            // se a quantidade de partes for impar, a ultima passa para a proxima rodada
            byte[][] novasPartes = new byte [misturadoras.length + partes.length%2][];
            for (int i=0; i<misturadoras.length; i++)
            {
                misturadoras[i].join ();
                novasPartes[i] = misturadoras[i].getResultado ();
            }

            if (partes.length%2 != 0)
                novasPartes[novasPartes.length-1] = partes[partes.length-1];

            partes = novasPartes;
            rodada++;
        }

        return partes[0];
    }

    private static void encerrar (ArrayList<Parceiro> servidores)
    {
        for (Parceiro servidor : servidores)
        {
            try
            {
                servidor.receba (new PedidoParaSair ());
            }
            catch (Exception erro)
            {} // o servidor pode ja ter sido desligado
        }
    }

    private static String descreverDivisao
    (ArrayList<String> nomes, ArrayList<Integer> processadores, int[] tamanhos)
    {
        StringBuilder texto = new StringBuilder ();
        for (int i=0; i<nomes.size(); i++)
            texto.append (nomes.get(i)+" -> "+processadores.get(i)+" processadores, "
                          +tamanhos[i]+" elementos\n");

        return texto.toString();
    }

    private static int lerInteiro (String pergunta)
    {
        for(;;)
        {
            System.out.print (pergunta);
            try
            {
                return Teclado.getUmInt();
            }
            catch (Exception erro)
            {
                System.err.println ("Digite um numero inteiro valido!\n");
            }
        }
    }

    private static void imprimirVetor (byte[] vetor, int inicio, int fim)
    {
        StringBuilder texto = new StringBuilder ();
        for (int i=inicio; i<=fim; i++)
            texto.append (vetor[i]).append (' ');

        System.out.println (texto);
    }

    private static boolean estaOrdenado (byte[] vetor)
    {
        for (int i=1; i<vetor.length; i++)
            if (vetor[i-1] > vetor[i])
                return false;

        return true;
    }
}
