/*
 * Document   : CargaExcelRuralModel
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package in.co.sneh.model;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import org.apache.commons.fileupload2.core.FileItemInput;

/**
 * Class Carga requerimiento excel unidades rurales
 *
 * @author sistemas_cedis
 * @version 1.40
 */
public class CargaExcelRuralModel {

    /**
     * Metodo boolean guarda el archivo excel en la ruta para procesarla
     *
     * @return true o false
     */
    public static boolean processFile(String path, FileItemInput item) {
        try {
            File f = new File(path + File.separator + "exceles" + File.separator);
            if (!f.exists()) {
                f.mkdir();
            }
            File savedFile = new File(f.getAbsolutePath() + File.separator + mx.medalfa.sialss.seguridad.SubidaSegura.nombreSeguro(item.getName()));
            FileOutputStream fos = new FileOutputStream(savedFile);
            InputStream is = item.getInputStream();
            int x = 0;
            byte[] b = new byte[1024];
            while ((x = is.read(b)) != -1) {
                fos.write(b, 0, x);
            }
            fos.flush();
            fos.close();
            return true;
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        return false;
    }
}
