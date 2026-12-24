package com.minephone.client;

/** Evalúa + - * / y paréntesis. */
public final class Calc {
    private final String s;
    private int i;
    private Calc(String s) { this.s = s.replace(" ", "").replace(',', '.'); }

    public static String eval(String text) {
        try {
            Calc c = new Calc(text);
            double v = c.sum();
            if (c.i < c.s.length() || !Double.isFinite(v)) return "Error";
            return v == Math.rint(v) && Math.abs(v) < 1e15 ? Long.toString((long) v) : Double.toString(v);
        } catch (RuntimeException e) { return "Error"; }
    }
    private boolean eat(char c) {
        if (i < s.length() && s.charAt(i) == c) { i++; return true; }
        return false;
    }
    private double sum() {
        double v = product();
        while (true) {
            if (eat('+')) v += product();
            else if (eat('-')) v -= product();
            else return v;
        }
    }
    private double product() {
        double v = atom();
        while (true) {
            if (eat('*')) v *= atom();
            else if (eat('/')) v /= atom();
            else return v;
        }
    }
    private double atom() {
        if (eat('-')) return -atom();
        if (eat('(')) {
            double v = sum();
            if (!eat(')')) throw new IllegalStateException();
            return v;
        }
        int start = i;
        while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
        return Double.parseDouble(s.substring(start, i));
    }
}
