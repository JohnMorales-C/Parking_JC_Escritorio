package com.example.view;

import com.example.dao.*;
import com.example.model.Cliente;
import com.example.security.AccesoService;
import java.awt.*;
import javax.swing.*;

/** Ejecutar únicamente con la copia aislada creada por probar_responsables.php. */
public final class ResponsableRegistroIntegracionTest {
    private static <T> T encontrar(Container c,Class<T> type){
        for(Component x:c.getComponents()){
            if(type.isInstance(x))return type.cast(x);
            if(x instanceof Container child){T found=encontrar(child,type);if(found!=null)return found;}
        }return null;
    }
    public static void main(String[] args)throws Exception {
        if(!System.getProperty("parqueadero.jdbc.url","").matches("jdbc:mysql://localhost:3306/parqueadero_responsables_qa_[a-f0-9]{12}"))throw new IllegalStateException("Solo QA");
        new AccesoService().ingresar("qa_operador","ResponsablesQA2026!".toCharArray());
        Cliente c=new Cliente();c.setNombre("Cliente Java responsable");c.setDocumento("QA-RESP-JAVA");c.setTelefono("");c.setCorreo("");
        ClienteDAO dao=new ClienteDAO();if(!dao.insertar(c))throw new AssertionError("Crear");
        int id=dao.listar().stream().filter(x->x.getDocumento().equals(c.getDocumento())).findFirst().orElseThrow().getIdCliente();
        var rows=new ResponsableDAO().consultar("cliente",id);
        if(rows.size()!=1||!rows.get(0).usuario().equals("qa_operador")||!rows.get(0).rol().equals("Operador")||!rows.get(0).origen().equals("JAVA"))throw new AssertionError("Autor Java incorrecto");
        JTable[] table=new JTable[1];ResponsableRegistroPanel[] panel=new ResponsableRegistroPanel[1];
        SwingUtilities.invokeAndWait(()->{
            ClienteView view=new ClienteView();table[0]=encontrar(view,JTable.class);panel[0]=encontrar(view,ResponsableRegistroPanel.class);
            for(int row=0;row<table[0].getRowCount();row++)if(((Number)table[0].getValueAt(row,0)).intValue()==id)table[0].setRowSelectionInterval(row,row);
        });
        String[] text={""};long until=System.nanoTime()+10_000_000_000L;
        while(System.nanoTime()<until){SwingUtilities.invokeAndWait(()->text[0]=encontrar(panel[0],JTextArea.class).getText());if(text[0].contains("qa_operador"))break;Thread.sleep(50);}
        if(!text[0].contains("qa_operador")||!text[0].contains("Perfil: Operador"))throw new AssertionError("Panel no actualiza: "+text[0]);
        SwingUtilities.invokeAndWait(()->table[0].clearSelection());
        SwingUtilities.invokeAndWait(()->text[0]=encontrar(panel[0],JTextArea.class).getText());
        if(text[0].contains("qa_operador"))throw new AssertionError("Autor de otra selección visible");
        System.out.println("Autoría y panel Swing verificados");
    }
}
