package shadow.space.demo;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/** Transparent, resolution-independent marks for the ink theme. */
public class Ink extends View {
    private final String kind;
    private int ink;
    void tint(int color){ink=color;invalidate();}
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();



    public Ink(Context c, String kind, int color) {
        super(c);
        this.kind = kind;
        ink = color;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    private void pen(float width, int opacity) {
        p.setColor(ink);
        p.setAlpha(Color.alpha(ink) * opacity / 255);
        p.setStyle(width == 0 ? Paint.Style.FILL : Paint.Style.STROKE);
        p.setStrokeWidth(width);
        path.rewind();
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (getWidth() == 0 || getHeight() == 0) return;
        c.save();
        if ("scene".equals(kind)) {
            c.scale(getWidth()/360f, getHeight()/136f);
            scene(c);
        } else {
            boolean circle = "ring".equals(kind) || "brush".equals(kind);
            float size = Math.min(getWidth(), getHeight());
            c.translate((getWidth()-size)/2, (getHeight()-size)/2);
            float scale = size / (circle ? 112f : 24f);
            c.scale(scale, scale);
            if (circle) circle(c); else glyph(c);
        }
        c.restore();
    }

    private void glyph(Canvas c) {
        pen(1.75f,255);
        switch (kind) {
            case "home":
                path.moveTo(2,19); path.lineTo(10,5); path.lineTo(15,13);
                path.lineTo(17,10); path.lineTo(22,19); path.close();
                path.moveTo(7,10.5f); path.lineTo(10,13); path.lineTo(13,10); break;
            case "apps":
                for(int x=3;x<=14;x+=11) for(int y=3;y<=14;y+=11)
                    path.addRoundRect(x,y,x+7,y+7,2,2,Path.Direction.CW);
                break;
            case "settings":
                for(int i=0;i<2;i++) {
                    int x=9+6*i,y=7+10*i;
                    path.moveTo(2,y); path.lineTo(x-3,y); path.addCircle(x,y,3,Path.Direction.CW);
                    path.moveTo(x+3,y); path.lineTo(22,y);
                }
                break;
            case "moon":
                path.moveTo(9,2.8f); path.cubicTo(-1,6,1,21.5f,12,21.5f);
                path.quadTo(18.5f,21,21.2f,15); path.cubicTo(13,18,6,11,9,2.8f); path.close(); break;
            case "plus": path.moveTo(4,12); path.lineTo(20,12); path.moveTo(12,4); path.lineTo(12,20); break;
        }
        c.drawPath(path,p);
    }

    private void circle(Canvas c) {
        pen(7,248);
        path.moveTo(79,13);path.cubicTo(24,-14,-18,66,27,94);
        path.cubicTo(78,126,134,50,80,15);c.drawPath(path,p);
        pen(1.7f,202);path.moveTo(88,13);path.cubicTo(38,-24,-20,46,20,90);
        path.moveTo(93,24);path.quadTo(110,47,101,68);c.drawPath(path,p);
        if ("ring".equals(kind)) {
            pen(7,255);
            path.moveTo(34,55); path.lineTo(48,69); path.lineTo(77,35);
            c.drawPath(path,p);
        } else {
            pen(6,230); c.drawLine(56,34,56,58,p); pen(0,240); c.drawCircle(56,73,3.8f,p);
        }
    }

    private void ridge(Canvas c,int alpha,float floor,float... pts) {
        pen(0,alpha);
        float top=floor;
        path.moveTo(pts[0],floor);
        for(int i=0;i<pts.length;i+=2) {
            top=Math.min(top,pts[i+1]); path.lineTo(pts[i],pts[i+1]);
            if(i+3<pts.length) for(int j=1;j<8;j++) {
                float f=j/8f;
                path.lineTo(pts[i]+(pts[i+2]-pts[i])*f,pts[i+1]+(pts[i+3]-pts[i+1])*f+(float)Math.sin(i*12+j*8.3)*.84f);
            }
        }
        path.lineTo(pts[pts.length-2],floor); path.close();
        p.setShader(new LinearGradient(0,top,0,floor,ink|0xff000000,ink&0xffffff,Shader.TileMode.CLAMP));
        c.drawPath(path,p); p.setShader(null);
    }

    private void bird(Canvas c,float x,float y,float s) {
        pen(1.2f*s,190); path.moveTo(x-7*s,y-s); path.quadTo(x-2*s,y-s,x,y+2*s);
        path.quadTo(x+2*s,y-3*s,x+8*s,y-4*s); c.drawPath(path,p);
    }

    private void scene(Canvas c) {
        pen(0,255); p.setColor(0xe4c14b37);
        c.save(); c.translate(288,36); c.scale(360f*getHeight()/(136f*getWidth()),1); c.drawCircle(0,0,15,p); c.restore();
        ridge(c,62,99, 68,98,130,80,154,83,194,61,203,63,230,41,242,48,249,45,279,64,318,37,335,33,360,18);
        ridge(c,97,103, 134,102,181,88,212,69,219,72,238,60,258,73,276,66,294,57,305,58,324,41,341,54,360,48);
        ridge(c,142,107, 232,106,267,92,293,87,312,77,319,78,349,55,360,58);
        ridge(c,114,118, 0,77,18,81,34,90,54,91,79,103,109,108,159,117);
        ridge(c,184,114, 267,113,302,103,329,99,348,85,360,81);
        bird(c,220,26,.94f); bird(c,200,37,.62f); bird(c,240,29,.48f);
        pen(.8f,58);
        c.drawLine(18,119,127,119,p); c.drawLine(91,124,165,124,p); c.drawLine(175,115,256,115,p);
        c.drawLine(209,119,239,119,p); c.drawLine(269,112,344,112,p); c.drawLine(287,116,310,116,p);
        pen(0,220); path.moveTo(186,106); path.quadTo(208,111,237,105); path.lineTo(230,111);
        path.quadTo(213,113,193,111); path.close(); c.drawPath(path,p);
        path.rewind(); path.moveTo(194,108); path.quadTo(201,93,211,108); path.close(); c.drawPath(path,p);
        c.drawCircle(220,99,1.55f,p); pen(2.5f,221); c.drawLine(219,102,217,107,p);
        pen(.85f,210); c.drawLine(219,102,224,104,p); c.drawLine(221,105,242,96,p);
    }
}
