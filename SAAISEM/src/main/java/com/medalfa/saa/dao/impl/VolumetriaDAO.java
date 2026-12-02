/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.medalfa.saa.dao.impl;

import com.medalfa.saa.model.Volumetria;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author HP-MEDALFA
 */
public class VolumetriaDAO {

    Connection c;

    public VolumetriaDAO(Connection c) {
        this.c = c;
    }

    public boolean update(Volumetria v) {
        try {
            String queryString = "UPDATE volumetria "
                    + "SET "
                    + "pesoPieza = ?, "
                    + "unidadPesoPieza = ?, "
                    + "pesoCaja = ?, "
                    + "unidadPesoCaja = ?, "
                    + "pesoConcentrada = ?, "
                    + "unidadPesoConcentrada = ?, "
                    + "pesoTarima = ?, "
                    + "unidadPesoTarima = ?, "
                    + "altoPieza = ?, "
                    + "anchoPieza = ?, "
                    + "largoPieza = ?, "
                    + "unidadVolPieza = ?, "
                    + "altoCaja = ?, "
                    + "anchoCaja = ?, "
                    + "largoCaja = ?, "
                    + "unidadVolCaja = ?, "
                    + "altoConcentrada = ?, "
                    + "anchoConcentrada = ?, "
                    + "largoConcentrada = ?, "
                    + "unidadVolConcentrada = ?, "
                    + "altoTarima = ?, "
                    + "anchoTarima = ?, "
                    + "largoTarima = ?, "
                    + "unidadVolTarima = ? "
                    + "WHERE id = ?;";
            PreparedStatement ps = this.c.prepareStatement(queryString);
            ps.setObject(1, v.getPesoPieza(), java.sql.Types.DOUBLE);
            ps.setString(2, v.getUnidadPesoPieza());
            ps.setObject(3, v.getPesoCaja(), java.sql.Types.DOUBLE);
            ps.setString(4, v.getUnidadPesoCaja());
            ps.setObject(5, v.getPesoConcentrada(), java.sql.Types.DOUBLE);
            ps.setString(6, v.getUnidadPesoConcentrada());
            ps.setObject(7, v.getPesoTarima(), java.sql.Types.DOUBLE);
            ps.setString(8, v.getUnidadPesoTarima());
            ps.setObject(9, v.getAltoPieza(), java.sql.Types.DOUBLE);
            ps.setObject(10, v.getAnchoPieza(), java.sql.Types.DOUBLE);
            ps.setObject(11, v.getLargoPieza(), java.sql.Types.DOUBLE);
            ps.setString(12, v.getUnidadVolPieza());
            ps.setObject(13, v.getAltoCaja(), java.sql.Types.DOUBLE);
            ps.setObject(14, v.getAnchoCaja(), java.sql.Types.DOUBLE);
            ps.setObject(15, v.getLargoCaja(), java.sql.Types.DOUBLE);
            ps.setString(16, v.getUnidadVolCaja());
            ps.setObject(17, v.getAltoConcentrada(), java.sql.Types.DOUBLE);
            ps.setObject(18, v.getAnchoConcentrada(), java.sql.Types.DOUBLE);
            ps.setObject(19, v.getLargoConcentrada(), java.sql.Types.DOUBLE);
            ps.setString(20, v.getUnidadVolConcentrada());
            ps.setObject(21, v.getAltoTarima(), java.sql.Types.DOUBLE);
            ps.setObject(22, v.getAnchoTarima(), java.sql.Types.DOUBLE);
            ps.setObject(23, v.getLargoTarima(), java.sql.Types.DOUBLE);
            ps.setString(24, v.getUnidadVolTarima());
            ps.setInt(25, v.getId());
            System.out.println(ps);
            ps.executeUpdate();
            return true;
        } catch (SQLException ex) {
            Logger.getLogger(VolumetriaDAO.class.getName()).log(Level.SEVERE, null, ex);
        }
        return false;
    }

    /** Inserta con columnas explícitas (la versión anterior insertaba por posición en columnas equivocadas). */
    public Volumetria save(Volumetria v) {
        try {
            v.setId(mx.medalfa.sialss.inventario.VolumetriaCaptura.guardar(this.c, v, null, null, null, null));
            return v;
        } catch (SQLException ex) {
            Logger.getLogger(VolumetriaDAO.class.getName()).log(Level.SEVERE, null, ex);
        }
        return null;
    }

    public Volumetria findById(Integer idVolumetria) {
        try {
            String queryString = "SELECT * from volumetria where id = ?";
            PreparedStatement ps = this.c.prepareStatement(queryString);
            ps.setInt(1, idVolumetria);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return this.buildEntity(rs);
            }
        } catch (SQLException ex) {
            Logger.getLogger(VolumetriaDAO.class.getName()).log(Level.SEVERE, null, ex);
        }
        return null;
    }

    private Volumetria buildEntity(ResultSet rs) {
        try {
            Volumetria v = new Volumetria();
            v.setId(rs.getInt("id"));
            v.setPesoPieza(rs.getObject("pesoPieza", Double.class));
            v.setUnidadPesoPieza(rs.getString("unidadPesoPieza"));
            v.setPesoCaja(rs.getObject("pesoCaja", Double.class));
            v.setUnidadPesoCaja(rs.getString("unidadPesoCaja"));
            v.setPesoConcentrada(rs.getObject("pesoConcentrada", Double.class));
            v.setUnidadPesoConcentrada(rs.getString("unidadPesoConcentrada"));
            v.setPesoTarima(rs.getObject("pesoTarima", Double.class));
            v.setUnidadPesoTarima(rs.getString("unidadPesoTarima"));
            v.setAltoPieza(rs.getObject("altoPieza", Double.class));
            v.setAnchoPieza(rs.getObject("anchoPieza", Double.class));
            v.setLargoPieza(rs.getObject("largoPieza", Double.class));
            v.setUnidadVolPieza(rs.getString("unidadVolPieza"));
            v.setAnchoCaja(rs.getObject("anchoCaja", Double.class));
            v.setAltoCaja(rs.getObject("altoCaja", Double.class));
            v.setLargoCaja(rs.getObject("largoCaja", Double.class));
            v.setUnidadVolCaja(rs.getString("unidadVolCaja"));
            v.setAltoConcentrada(rs.getObject("altoConcentrada", Double.class));
            v.setAnchoConcentrada(rs.getObject("anchoConcentrada", Double.class));
            v.setLargoConcentrada(rs.getObject("largoConcentrada", Double.class));
            v.setUnidadVolConcentrada(rs.getString("unidadVolConcentrada"));
            v.setAltoTarima(rs.getObject("altoTarima", Double.class));
            v.setAnchoTarima(rs.getObject("anchoTarima", Double.class));
            v.setLargoTarima(rs.getObject("largoTarima", Double.class));
            v.setUnidadVolTarima(rs.getString("unidadVolTarima"));

            return v;
        } catch (SQLException ex) {
            Logger.getLogger(VolumetriaDAO.class.getName()).log(Level.SEVERE, null, ex);
        }
        return null;
    }
}
