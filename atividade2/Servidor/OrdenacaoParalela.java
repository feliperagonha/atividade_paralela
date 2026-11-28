import java.util.Arrays;

// Ordenacao da atividade 1, usada pela SupervisoraDeConexao: divide o vetor
// entre threads Ordenadora (uma por processador, deixando um livre) e junta
// as partes em rodadas de threads Misturadora.
public final class OrdenacaoParalela
{
    private OrdenacaoParalela ()
    {} // so tem metodos estaticos

    public static byte[] ordenar (byte[] vetor) throws InterruptedException
    {
        if (vetor.length < 2)
            return Arrays.copyOf (vetor, vetor.length);

        int processadores         = Runtime.getRuntime().availableProcessors();
        int quantidadeOrdenadoras = Math.max (1, processadores-1);
        quantidadeOrdenadoras     = Math.min (quantidadeOrdenadoras, vetor.length);

        Ordenadora[] ordenadoras = new Ordenadora [quantidadeOrdenadoras];
        int tamanhoBase = vetor.length / quantidadeOrdenadoras;
        int resto       = vetor.length % quantidadeOrdenadoras;
        int posicao     = 0;

        for (int i=0; i<quantidadeOrdenadoras; i++)
        {
            int tamanhoParte = tamanhoBase + (i<resto ? 1 : 0);

            ordenadoras[i] = new Ordenadora (Arrays.copyOfRange (vetor, posicao, posicao+tamanhoParte));
            ordenadoras[i].setName ("Ordenadora-"+(i+1));
            ordenadoras[i].start ();

            posicao += tamanhoParte;
        }

        byte[][] partes = new byte [quantidadeOrdenadoras][];
        for (int i=0; i<ordenadoras.length; i++)
        {
            ordenadoras[i].join ();
            partes[i] = ordenadoras[i].getResultado ();
        }

        int rodada = 1;
        while (partes.length > 1)
        {
            Misturadora[] misturadoras = new Misturadora [partes.length/2];

            for (int i=0; i<misturadoras.length; i++)
            {
                misturadoras[i] = new Misturadora (partes[2*i], partes[2*i+1]);
                misturadoras[i].setName ("Misturadora-"+rodada+"-"+(i+1));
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

    public static byte[] mergear (byte[] vetor1, byte[] vetor2) throws InterruptedException
    {
        Misturadora misturadora = new Misturadora (vetor1, vetor2);
        misturadora.setName ("Misturadora");
        misturadora.start ();
        misturadora.join  ();
        return misturadora.getResultado ();
    }
}
