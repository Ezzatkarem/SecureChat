package com.securechat.client;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Vector icons drawn with Java2D, so the app needs no image files. */
public final class Icons {

    private Icons() {}

    private static Graphics2D prep(Graphics2D g, Color c, float width) {
        g.setColor(c);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        return g;
    }

    /** Microphone. */
    public static void mic(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 10f);
        float w = s * 0.30f, h = s * 0.44f;
        float x = (s - w) / 2f, y = s * 0.10f;
        g2.fill(new RoundRectangle2D.Float(x, y, w, h, w, w));
        g2.draw(new java.awt.geom.Arc2D.Float(s * 0.22f, s * 0.30f, s * 0.56f, s * 0.42f, 180, 180, java.awt.geom.Arc2D.OPEN));
        g2.draw(new java.awt.geom.Line2D.Float(s / 2f, s * 0.72f, s / 2f, s * 0.86f));
        g2.draw(new java.awt.geom.Line2D.Float(s * 0.34f, s * 0.86f, s * 0.66f, s * 0.86f));
        g2.dispose();
    }

    /** Video camera. */
    public static void video(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 12f);
        g2.fill(new RoundRectangle2D.Float(s * 0.10f, s * 0.28f, s * 0.52f, s * 0.44f, s * 0.14f, s * 0.14f));
        Path2D p = new Path2D.Float();
        p.moveTo(s * 0.66f, s * 0.40f);
        p.lineTo(s * 0.88f, s * 0.28f);
        p.lineTo(s * 0.88f, s * 0.72f);
        p.lineTo(s * 0.66f, s * 0.60f);
        p.closePath();
        g2.fill(p);
        g2.dispose();
    }

    /** Document (attach a file). */
    public static void clip(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 12f);
        g2.draw(new RoundRectangle2D.Float(s * 0.24f, s * 0.10f, s * 0.52f, s * 0.80f, s * 0.16f, s * 0.16f));
        g2.draw(new java.awt.geom.Line2D.Float(s * 0.38f, s * 0.40f, s * 0.62f, s * 0.40f));
        g2.draw(new java.awt.geom.Line2D.Float(s * 0.38f, s * 0.58f, s * 0.62f, s * 0.58f));
        g2.dispose();
    }

    /** Paper plane (send). */
    public static void send(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 12f);
        Path2D p = new Path2D.Float();
        p.moveTo(s * 0.14f, s * 0.50f);
        p.lineTo(s * 0.88f, s * 0.14f);
        p.lineTo(s * 0.60f, s * 0.86f);
        p.lineTo(s * 0.46f, s * 0.58f);
        p.closePath();
        g2.fill(p);
        g2.dispose();
    }

    /** Play triangle. */
    public static void play(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 12f);
        Path2D p = new Path2D.Float();
        p.moveTo(s * 0.34f, s * 0.24f);
        p.lineTo(s * 0.80f, s * 0.50f);
        p.lineTo(s * 0.34f, s * 0.76f);
        p.closePath();
        g2.fill(p);
        g2.dispose();
    }

    /** Download arrow into a tray (save as). */
    public static void save(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 11f);
        g2.draw(new java.awt.geom.Line2D.Float(s * 0.50f, s * 0.14f, s * 0.50f, s * 0.62f));
        Path2D p = new Path2D.Float();
        p.moveTo(s * 0.30f, s * 0.44f);
        p.lineTo(s * 0.50f, s * 0.66f);
        p.lineTo(s * 0.70f, s * 0.44f);
        g2.draw(p);
        g2.draw(new java.awt.geom.Line2D.Float(s * 0.22f, s * 0.84f, s * 0.78f, s * 0.84f));
        g2.dispose();
    }

    /** Plus sign (new group). */
    public static void plus(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 9f);
        g2.draw(new java.awt.geom.Line2D.Float(s * 0.50f, s * 0.22f, s * 0.50f, s * 0.78f));
        g2.draw(new java.awt.geom.Line2D.Float(s * 0.22f, s * 0.50f, s * 0.78f, s * 0.50f));
        g2.dispose();
    }

    /** Two people (group rooms). */
    public static void people(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 13f);
        g2.fillOval((int) (s * 0.14f), (int) (s * 0.26f), (int) (s * 0.26f), (int) (s * 0.26f));
        g2.fillOval((int) (s * 0.52f), (int) (s * 0.22f), (int) (s * 0.30f), (int) (s * 0.30f));
        g2.draw(new java.awt.geom.Arc2D.Float(s * 0.08f, s * 0.56f, s * 0.40f, s * 0.34f, 0, 180, java.awt.geom.Arc2D.OPEN));
        g2.draw(new java.awt.geom.Arc2D.Float(s * 0.46f, s * 0.52f, s * 0.44f, s * 0.38f, 0, 180, java.awt.geom.Arc2D.OPEN));
        g2.dispose();
    }

    /** Stop square (stop recording). */
    public static void stop(Graphics2D g, int s, Color c) {
        Graphics2D g2 = prep(g, c, s / 12f);
        g2.fill(new RoundRectangle2D.Float(s * 0.28f, s * 0.28f, s * 0.44f, s * 0.44f, s * 0.08f, s * 0.08f));
        g2.dispose();
    }

    /** Small filled circle, used for the online dot. */
    public static void dot(Graphics2D g, int s, Color c) {
        g.setColor(c);
        g.fillOval(0, 0, s, s);
    }
}
