// Pede a um servidor que junte (mergeie) duas partes ja ordenadas.
// Em cada rodada, o cliente roda varias delas ao mesmo tempo.
public class MisturadoraRemota extends Thread
{
    private Parceiro  servidor;
    private byte[]    vetor1;
    private byte[]    vetor2;
    private byte[]    resultado=null;
    private Exception erro=null;

    public MisturadoraRemota (Parceiro servidor, byte[] vetor1, byte[] vetor2) throws Exception
    {
        if (servidor==null)
            throw new Exception ("Servidor ausente");

        if (vetor1==null || vetor2==null)
            throw new Exception ("Vetor ausente");

        this.servidor = servidor;
        this.vetor1   = vetor1;
        this.vetor2   = vetor2;
    }

    public void run ()
    {
        System.out.println ("["+getName()+"] juntando "+this.vetor1.length+" + "+this.vetor2.length+" elementos");
        this.servidor.iniciarOperacao();

        try
        {
            this.servidor.receba (new PedidoDeMergeamento (this.vetor1, this.vetor2));

            Comunicado comunicado = null;
            do
            {
                comunicado = (Comunicado)this.servidor.espie ();
            }
            while (!(comunicado instanceof MergeamentoPronto));
            this.servidor.envie ();

            this.servidor.receba (new PedidoDeResultado ());
            do
            {
                comunicado = (Comunicado)this.servidor.espie ();
            }
            while (!(comunicado instanceof Resultado));
            Resultado resultado = (Resultado)this.servidor.envie ();

            this.resultado = resultado.getVetorResultante ();
        }
        catch (Exception erro)
        {
            this.erro = erro;
        }
        finally
        {
            this.servidor.terminarOperacao();
        }
    }

    // chamar depois do join
    public byte[] getResultado () throws Exception
    {
        if (this.erro!=null)
            throw new Exception (getName()+": "+this.erro.getMessage());

        return this.resultado;
    }
}
