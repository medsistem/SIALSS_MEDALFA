/*
 * Document   : RequeridoVOList
 * Created on : 26/02/2025
 * Author     : sistemas_cedis
 * Updated on : 07/12/2026
 */
package com.medalfa.saa.vo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 *
 * @author sistemas_cedis
 */
public class RequeridoVOList {

    public List<RequeridoVO> list;

    public RequeridoVOList() {
        list = new ArrayList<>();
    }

    public List<RequeridoVO> getList() {
        return list;
    }

    public void setList(List<RequeridoVO> list) {
        this.list = list;
    }

    public void add(RequeridoVO element) {
        this.list.add(element);
    }

    public void add(List<RequeridoVO> elements) {
        this.list.addAll(elements);
    }

//    public List<RequeridoVO> sort() {
//        Collections.sort(list);
//        return this.list;
//    }
}
