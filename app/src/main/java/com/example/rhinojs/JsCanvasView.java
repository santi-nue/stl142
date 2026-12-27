package com.example.rhinojs;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class JsCanvasView extends View {

    private static final int RECT = 1;
    private static final int CIRCLE = 2;
    private static final int LINE = 3;
    private static final int TEXT = 4;

    private final List<Op> ops = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int background = Color.BLACK;

    public JsCanvasView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void clear(String color) {
        synchronized (ops) {
            ops.clear();
            background = parseColor(color);
        }
        postInvalidateOnAnimation();
    }

    public void fillRect(double x, double y, double w, double h, String color) {
        Op op = new Op();
        op.type = RECT;
        op.x = (float) x;
        op.y = (float) y;
        op.w = (float) w;
        op.h = (float) h;
        op.color = parseColor(color);
        add(op);
    }

    public void circle(double cx, double cy, double radius, String color) {
        Op op = new Op();
        op.type = CIRCLE;
        op.x = (float) cx;
        op.y = (float) cy;
        op.r = (float) radius;
        op.color = parseColor(color);
        add(op);
    }

    public void line(double x1, double y1, double x2, double y2,
                     double width, String color) {
        Op op = new Op();
        op.type = LINE;
        op.x = (float) x1;
        op.y = (float) y1;
        op.x2 = (float) x2;
        op.y2 = (float) y2;
        op.size = (float) width;
        op.color = parseColor(color);
        add(op);
    }

    public void text(String text, double x, double y,
                     double size, String color) {
        Op op = new Op();
        op.type = TEXT;
        op.text = text;
        op.x = (float) x;
        op.y = (float) y;
        op.size = (float) size;
        op.color = parseColor(color);
        add(op);
    }

    private void add(Op op) {
        synchronized (ops) {
            ops.add(op);
        }
        postInvalidateOnAnimation();
    }

    private int parseColor(String color) {
        if (color == null) return Color.WHITE;
        try {
            return Color.parseColor(color);
        } catch (IllegalArgumentException e) {
            return Color.WHITE;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(background);

        synchronized (ops) {
            for (Op op : ops) {
                paint.setColor(op.color);
                paint.setStyle(Paint.Style.FILL);

                switch (op.type) {
                    case RECT:
                        canvas.drawRect(op.x, op.y, op.x + op.w, op.y + op.h, paint);
                        break;

                    case CIRCLE:
                        canvas.drawCircle(op.x, op.y, op.r, paint);
                        break;

                    case LINE:
                        paint.setStyle(Paint.Style.STROKE);
                        paint.setStrokeWidth(op.size);
                        canvas.drawLine(op.x, op.y, op.x2, op.y2, paint);
                        break;

                    case TEXT:
                        paint.setTextSize(op.size);
                        canvas.drawText(op.text, op.x, op.y, paint);
                        break;
                }
            }
        }
    }

    private static class Op {
        int type;
        float x, y, w, h, r;
        float x2, y2;
        float size;
        String text;
        int color;
    }
}
