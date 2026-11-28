import java.io.*;
import java.net.*;
import java.util.*;

public class SupervisoraDeConexao extends Thread
{
    private byte[]              vetorResultante=null; // da ultima ordenacao ou mergeamento
    private Parceiro            usuario;
    private Socket              conexao;
    private ArrayList<Parceiro> usuarios;

    public SupervisoraDeConexao
    (Socket conexao, ArrayList<Parceiro> usuarios)
    throws Exception
    {
        if (conexao==null)
            throw new Exception ("Conexao ausente");

        if (usuarios==null)
            throw new Exception ("Usuarios ausentes");

        this.conexao  = conexao;
        this.usuarios = usuarios;
    }

    public void run ()
    {

        ObjectOutputStream transmissor;
        try
        {
            transmissor =
            new ObjectOutputStream(
            this.conexao.getOutputStream());
        }
        catch (Exception erro)
        {
            return;
        }

        ObjectInputStream receptor=null;
        try
        {
            receptor=
            new ObjectInputStream(
            this.conexao.getInputStream());
        }
        catch (Exception err0)
        {
            try
            {
                transmissor.close();
            }
            catch (Exception falha)
            {} // so tentando fechar antes de acabar a thread

            return;
        }

        try
        {
            this.usuario =
            new Parceiro (this.conexao,
                          receptor,
                          transmissor);
        }
        catch (Exception erro)
        {} // sei que passei os parametros corretos

        try
        {
            synchronized (this.usuarios)
            {
                this.usuarios.add (this.usuario);
            }


            for(;;)
            {
                Comunicado comunicado = this.usuario.envie ();

                if (comunicado==null)
                    return;
                else if (comunicado instanceof PedidoDeOrdenacao)
                {
                    PedidoDeOrdenacao pedidoDeOrdenacao = (PedidoDeOrdenacao)comunicado;
                    System.out.println ("[Supervisora] Pedido: "+pedidoDeOrdenacao);

                    this.vetorResultante = OrdenacaoParalela.ordenar (pedidoDeOrdenacao.getVetor());
                    this.usuario.receba (new OrdenacaoPronta ());
                }
                else if (comunicado instanceof PedidoDeMergeamento)
                {
                    PedidoDeMergeamento pedidoDeMergeamento = (PedidoDeMergeamento)comunicado;
                    System.out.println ("[Supervisora] Pedido: "+pedidoDeMergeamento);

                    this.vetorResultante = OrdenacaoParalela.mergear (pedidoDeMergeamento.getVetor1(),
                                                                      pedidoDeMergeamento.getVetor2());
                    this.usuario.receba (new MergeamentoPronto ());
                }
                else if (comunicado instanceof PedidoDeResultado)
                {
                    this.usuario.receba (new Resultado (this.vetorResultante));
                    this.vetorResultante = null; // ja foi entregue; libera a memoria
                }
                else if (comunicado instanceof PedidoDeCapacidade)
                {
                    this.usuario.receba (new Capacidade (Runtime.getRuntime().availableProcessors()));
                }
                else if (comunicado instanceof PedidoParaSair)
                {
                    synchronized (this.usuarios)
                    {
                        this.usuarios.remove (this.usuario);
                    }
                    this.usuario.adeus();
                    System.out.println ("[Supervisora] O cliente encerrou o uso do servidor.");
                    return;
                }
            }
        }
        catch (Exception erro)
        {
            synchronized (this.usuarios)
            {
                this.usuarios.remove (this.usuario);
            }

            try
            {
                transmissor.close ();
                receptor   .close ();
            }
            catch (Exception falha)
            {} // so tentando fechar antes de acabar a thread

            return;
        }
    }
}
