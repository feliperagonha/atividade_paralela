// Envia um pedaco do vetor a um servidor e espera ele ordenar.
// O cliente cria uma por servidor e inicia todas ao mesmo tempo.
public class OrdenadoraRemota extends Thread
{
    private Parceiro  servidor;
    private byte[]    parte;
    private byte[]    resultado=null;
    private Exception erro=null;

    public OrdenadoraRemota (Parceiro servidor, byte[] parte) throws Exception
    {
        if (servidor==null)
            throw new Exception ("Servidor ausente");

        if (parte==null)
            throw new Exception ("Parte ausente");

        this.servidor = servidor;
        this.parte    = parte;
    }

    public void run ()
    {
        System.out.println ("["+getName()+"] enviando "+this.parte.length+" elementos");
        this.servidor.iniciarOperacao();

        try
        {
            this.servidor.receba (new PedidoDeOrdenacao (this.parte));

            Comunicado comunicado = null;
            do
            {
                comunicado = (Comunicado)this.servidor.espie ();
            }
            while (!(comunicado instanceof OrdenacaoPronta));
            this.servidor.envie ();

            this.servidor.receba (new PedidoDeResultado ());
            do
            {
                comunicado = (Comunicado)this.servidor.espie ();
            }
            while (!(comunicado instanceof Resultado));
            Resultado resultado = (Resultado)this.servidor.envie ();

            this.resultado = resultado.getVetorResultante ();
            System.out.println ("["+getName()+"] recebeu a parte ordenada");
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
