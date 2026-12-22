/* Marbetes Surtido (Marbetes/genMarbete.jsp). Actualizado por sistemas_cedis el 22/12/2026: el folio llena solo el
   proyecto, la ruta, el número de ruta y un aproximado de marbetes (ban 3 de /marbetesGenerar); el número de marbetes
   es 1 por defecto y no puede ser 0 ni menor que 1. */
var marbetesFolio = {proyectos: [], opciones: null, ultimo: ''};

function marbetesMinimo() {
    var n = parseInt($("#marbetNumber").val(), 10);
    if (isNaN(n) || n < 1) {
        $("#marbetNumber").val(1);
        return 1;
    }
    return n;
}

/* Pone en pantalla los datos del proyecto elegido y busca la unidad. */
function marbetesAplicar(p) {
    $("#Nombre").val(String(p.proyecto));
    $("#RutaN").val(p.rutaN);
    if (p.ruta !== "") {
        $("#ruta").val(p.ruta);
    }
    $("#marbetNumber").val(p.marbetes > 0 ? p.marbetes : 1);
    $("#searchButton").click();
}

/* Con el folio: deja en Proyecto solo los proyectos donde existe y llena lo demás. */
function marbetesPorFolio() {
    var folio = $.trim($("#folNumber").val());
    if (folio === "" || folio === marbetesFolio.ultimo) {
        return;
    }
    marbetesFolio.ultimo = folio;
    if (marbetesFolio.opciones === null) {
        marbetesFolio.opciones = $("#Nombre").html();
    }
    $.ajax({
        url: "../marbetesGenerar",
        data: {ban: 3, folio: folio},
        type: 'POST',
        dataType: 'json',
        success: function (data) {
            var lista = data.proyectos || [];
            marbetesFolio.proyectos = lista;
            var sel = $("#Nombre");
            sel.html(marbetesFolio.opciones);
            $("#uniName").val("");
            if (lista.length === 0) {
                sel.val("0");
                alert("Folio inexistente");
                return;
            }
            sel.find("option").each(function () {
                var v = $(this).val();
                var esta = v === "0" && lista.length > 1;
                for (var i = 0; i < lista.length; i++) {
                    if (String(lista[i].proyecto) === v) { esta = true; }
                }
                if (!esta) { $(this).remove(); }
            });
            if (lista.length === 1) {
                marbetesAplicar(lista[0]);
            } else {
                sel.val("0");
                sel.focus();
            }
        },
        error: function () {
            marbetesFolio.ultimo = "";
            alert("No se pudieron leer los datos del folio. Intente de nuevo.");
        }
    });
}

$(function ()
{
    $("#folNumber").focus();
    $("#marbetNumber").val(1);
    $("#folNumber").on("change blur", marbetesPorFolio);
    $("#folNumber").on("keydown", function (e) {
        if (e.which === 13) { e.preventDefault(); marbetesPorFolio(); }
    });
    $("#folNumber").on("input", function () { marbetesFolio.ultimo = ""; });
    $("#Nombre").on("change", function () {
        var v = $(this).val();
        for (var i = 0; i < marbetesFolio.proyectos.length; i++) {
            if (String(marbetesFolio.proyectos[i].proyecto) === v) { marbetesAplicar(marbetesFolio.proyectos[i]); return; }
        }
    });
    $("#marbetNumber").on("change blur", marbetesMinimo);
    $("#searchButton").click(function () {
        var folio = $("#folNumber").val();
        var Nombre = $("#Nombre").val();
        var RutaN = $("#RutaN").val();
        if ((folio === "") || (Nombre === "0") || (RutaN === "0")) {
            alert("Ingresar valor a todos los campos Folio-Proyecto-Ruta");
        } else {
            $.ajax({
                url: "../marbetesGenerar",
                data: {ban: 0, folio: folio, Proyecto: Nombre},
                type: 'POST',
                async: false,
                success: function (data)
                {
                    if (data.unidad === "") {
                        alert("Folio inexistente");
                        $("#uniName").val("");
                        $("#RF").val("");
                        $("#Cont").val("");
                    } else {
                        $("#uniName").val(data.unidad);
                        $("#RF").val(data.RF);
                        $("#Proyecto").val(Nombre);
                        $("#Ct").val(data.Ct);
                    }
                },
                error: function (jqXHR, textStatus, errorThrown) {
                    alert("Error Contactar al departamento de sistemas");
                }
            });
        }
    });

    $("#generarMarbete").click(function ()
    {
        var folio = $("#folNumber").val();
        var unidad = $("#uniName").val();
        var marbetes = $("#marbetNumber").val();
        var nMarbetes = parseInt(marbetes, 10);
        var Proyecto = $("#Proyecto").val();
        var ruta = $("#ruta").val();
        var RF = $("#RF").val();
        var Ct = $("#Ct").val();
       // var Ruta = $("#ruta").val();
        var RutaN = $("#RutaN").val();
         
          
        if (folio === "") {
            alert("Ingresar número de folio.");
            return false;
        } else if (unidad === "") {
            alert("Ingresar Unidad de atención.");
            return false;
        } else if ((RutaN === "0") || (RutaN === "")) {
            alert("Ingresar el numero de Ruta");
        } else if (isNaN(nMarbetes) || nMarbetes < 1 || String(nMarbetes) !== $.trim(marbetes)) {
            $("#marbetNumber").val(1);
            alert("El número de marbetes debe ser 1 o más. Se puso 1; revise y vuelva a generar.");
            return false;
            //return false;
        } else {
            $.ajax({
                url: "../marbetesGenerar",
                data: {ban: 1, folio: folio, unidad: unidad, marbetes: marbetes, Proyecto: Proyecto, ruta: ruta, RutaN: RutaN},
                type: 'POST',
                async: false,
                success: function (data)
                {
                    if (data.msj === "realizado") {
                        $("#folNumber").val("");
                        $("#uniName").val("");
                        $("#marbetNumber").val("");
                        window.open("../Marbetes/MarbeteN.jsp?folio=" + folio + "&RF=" + RF + "&Proyecto=" + Proyecto + "&Ct=" + Ct + "&ruta=" + RutaN);
                    } else if (data.msj === "cantidad") {
                        alert(data.error);
                    } else {
                        alert("Error contactar al desarrollador de sistemas.");
                    }
                },
                error: function (jqXHR, textStatus, errorThrown) {
                    alert("Error Contactar al departamento de sistemas");
                }
            });
        }
    });
});


