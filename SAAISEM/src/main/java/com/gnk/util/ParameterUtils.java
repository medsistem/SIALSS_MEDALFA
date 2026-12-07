/*
 * Document   : ParameterUtils
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.gnk.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 *
 * @author sistemas_cedis
 */
public class ParameterUtils {

    public static String getParameter(String parameter, HttpServletRequest request) {
        String result = "";
        try {
            result = request.getParameter(parameter);
        } catch (Exception e) {
        }
        return result == null ? "" : result;
    }

}
