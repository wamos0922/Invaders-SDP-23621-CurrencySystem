package screen;

import engine.DrawManager;
import engine.DrawManager.SpriteType;
import entity.EnemyType;
import entity.Ship;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;

/** GOG-101: presentation-only exits for the first three Story bosses. */
final class StoryBossVictory {
    static final int QUEEN_FLY = 1150, QUEEN_FADE = 3100, QUEEN_END = 3700;
    static final int FLEET_IN = 900, FLEET_READY = 2350, FLEE = 2600;
    static final int PASS_WRECK = 4100, FLEET_FADE = 5400, FLEET_END = 6100;
    private static final EnemyType[] FLEET = {EnemyType.STINGER, EnemyType.MITE,
            EnemyType.COMET, EnemyType.STAR_EATER, EnemyType.NEBULA_WRAITH};
    private final int level, width, height, bx, by;
    private final double sx, sy, escapeY;
    private long started;

    StoryBossVictory(int level, int width, int height, int bx, int by,
                     double sx, double sy, long now) {
        if (level != 20 && level != 30) throw new IllegalArgumentException("Story boss exit");
        this.level = level; this.width = width; this.height = height;
        this.bx = bx; this.by = by; this.sx = sx; this.sy = sy;
        // Leave room below the player for every arriving enemy, even at the bottom edge.
        this.escapeY = Math.max(35, Math.min(height - 105, Math.max(sy - 62, by + 65)));
        this.started = now;
    }

    void resumeAfterPause(long millis) { started += Math.max(0, millis); }
    long elapsed(long now) { return Math.max(0, now - started); }
    boolean isFinished(long now) { return elapsed(now) >= (level == 20 ? QUEEN_END : FLEET_END); }
    static double clamp(double x) { return Math.max(0, Math.min(1, x)); }
    private static double smooth(double p) { p = clamp(p); return p*p*(3-2*p); }
    private static double mix(double a, double b, double p) { return a + (b-a)*p; }
    private static double progress(long t, int a, int b) { return clamp((t-a)/(double)(b-a)); }

    Point2D.Double player(long t) {
        if (level == 20) {
            double p = progress(t, QUEEN_FLY, QUEEN_FADE);
            return new Point2D.Double(sx, mix(sy, -45, p*p));
        }
        if (t < FLEE) {
            double p = smooth(progress(t, FLEET_IN, FLEET_READY));
            return new Point2D.Double(mix(sx, width/2.0, p), mix(sy, escapeY, p));
        }
        if (t <= PASS_WRECK) {
            double p = smooth(progress(t, FLEE, PASS_WRECK));
            return new Point2D.Double(mix(width/2.0, bx, p), mix(escapeY, by, p));
        }
        double p = progress(t, PASS_WRECK, FLEET_FADE - 350);
        return new Point2D.Double(bx, mix(by, -55, p));
    }

    /** Ten real Act 4 sprites: five from each side, then behind the player. */
    Point2D.Double enemy(int index, long t) {
        int row = index % FLEET.length;
        int side = index < FLEET.length ? -1 : 1;
        double cx = width/2.0;
        double flank = Math.min(width*.34, 56 + (row%2)*30);
        double x = cx + side*flank;
        double y = escapeY - 76 + row*27 + (side > 0 ? 8 : 0);
        // Stagger entry so the ships stream into a two-sided encirclement.
        double in = smooth(progress(t, FLEET_IN+row*80+(side > 0 ? 90 : 0), FLEET_READY));
        double edge = side < 0 ? -40 : width+40;
        if (t < FLEE) return new Point2D.Double(mix(edge,x,in), y);
        // Break formation and converge behind the escaping ship, without collisions.
        int delay = 340+row*85+(side > 0 ? 110 : 0);
        Point2D.Double leader = player(Math.max(FLEE,t-delay));
        double chase = smooth(progress(t,FLEE+row*55+(side > 0 ? 95 : 0),FLEE+950+row*55+(side > 0 ? 95 : 0)));
        double tailX = leader.x + side*(25+(row%2)*24) + 5*Math.sin(t/170.0+index);
        double tailY = leader.y + 44+row*19;
        return new Point2D.Double(mix(x,tailX,chase),mix(y,tailY,chase));
    }

    int fade(long t) {
        return (int)Math.round(255*progress(t,level==20?QUEEN_FADE:FLEET_FADE,
                level==20?QUEEN_END:FLEET_END));
    }

    void draw(DrawManager dm, Ship ship, Color skin, long now) {
        Graphics2D g = dm.getWorldGraphics();
        long t = elapsed(now);
        explosion(g,bx,by,t,level==30?4900:1700);
        if (level == 30 && t >= 900 && t < 4900) wreck(g,bx,by,t);
        Point2D.Double p = player(t);
        if (level == 30 && t >= FLEET_IN) {
            for (int i=0;i<2*FLEET.length;i++) {
                Point2D.Double e = enemy(i,t);
                EnemyType type = FLEET[i%FLEET.length];
                SpriteType frame = (t/220)%2==0 ? type.getFrameA() : type.getFrameB();
                double turn = Math.PI*smooth(progress(t,FLEE,FLEE+700));
                sprite(dm,frame,type.getColor(),e.x,e.y,1,turn);
            }
        }
        if (t >= (level==20?QUEEN_FLY:FLEE)) exhaust(g,p.x,p.y,ship.getHeight(),t);
        sprite(dm,ship.getIdleSprite(),skin,p.x,p.y,1,0);
    }

    /** Keep the original GOG-74 black hole clock, pull and fade. */
    static void drawBlackHole(DrawManager dm, BlackHoleScene hole, Ship ship, Color skin, long now) {
        Graphics2D g = dm.getWorldGraphics();
        int x=hole.getCenterX(), y=hole.getCenterY(), r=hole.getRadius(now);
        double spin=hole.getSpin(now);
        long t=(long)(spin/3.0*1000);
        explosion(g,x,y,t,1000);
        if (r>0) {
            Graphics2D fx=(Graphics2D)g.create();
            try {
                // Additional accretion rings and infalling pixel debris, under the original core.
                for(int i=0;i<3;i++) {
                    int a=(int)(r*(1.35+i*.42)), b=(int)(a*.7);
                    fx.setColor(new Color(255,100+i*35,75+i*50,90-i*20));
                    fx.drawOval(x-a,y-b,a*2,b*2);
                }
                for(int i=0;i<44;i++) {
                    double phase=(spin*.23+i*.137)%1;
                    double d=r*(1.05+2.5*(1-phase));
                    double a=spin+i*2.39996+phase*2;
                    fx.setColor(new Color(255,145+i%3*35,100+i%4*35,(int)(50+155*phase)));
                    fx.fillRect((int)(x+Math.cos(a)*d),(int)(y+Math.sin(a)*d*.78),2,2);
                }
            } finally { fx.dispose(); }
            dm.drawBlackHole(x,y,r,spin);
        }
        double scale=hole.getShipScale(now), p=hole.getPullProgress(now);
        if(scale>0) sprite(dm,ship.getIdleSprite(),skin,
                ship.getPositionX()+ship.getWidth()/2.0,ship.getPositionY()+ship.getHeight()/2.0,
                scale, p*p*Math.PI*2);
    }

    private static void sprite(DrawManager dm, SpriteType sprite, Color color,
                               double x,double y,double scale,double angle) {
        int[] size=dm.getSpriteSize(sprite);
        Graphics2D g=dm.getWorldGraphics();
        java.awt.geom.AffineTransform old=g.getTransform();
        java.awt.Paint paint=g.getPaint();
        try {
            g.translate(x,y); g.rotate(angle); g.scale(scale,scale);
            dm.drawSpriteScaled(sprite,-size[0],-size[1],2,color);
        } finally { g.setTransform(old); g.setPaint(paint); }
    }

    private static void exhaust(Graphics2D target,double x,double y,int h,long t) {
        Graphics2D g=(Graphics2D)target.create();
        try {
            int xx=(int)x, yy=(int)y+h/2;
            for(int i=0;i<7;i++) {
                int len=5+(int)((t/23+i*11)%14);
                g.setColor(new Color(i%2==0?90:255,210,255,190-i*20));
                g.fillRect(xx-7+i*2,yy,2,len);
            }
        } finally { g.dispose(); }
    }

    /** Slow-moving wreckage remains visible until the player flies through it. */
    private static void wreck(Graphics2D target,int x,int y,long t) {
        Graphics2D g=(Graphics2D)target.create();
        try {
            int alpha=(int)(190*(1-progress(t,4300,4900)));
            for(int i=0;i<15;i++) {
                double a=i*2.399963, r=11+i%5*8+(t-900)*.004;
                int xx=(int)(x+Math.cos(a)*r), yy=(int)(y+Math.sin(a)*r);
                g.setColor(new Color(106+i%3*35,93+i%4*15,103,alpha));
                g.fillRect(xx,yy,4+i%4*2,3+i%3);
                g.setColor(new Color(255,120+i%3*35,60,alpha));
                g.fillRect(xx,yy,2,2);
            }
        } finally { g.dispose(); }
    }

    /** Expanding pixel shockwave, sparks and fading wreck fragments. */
    private static void explosion(Graphics2D target,int x,int y,long t,int duration) {
        if(t<0||t>=duration)return;
        Graphics2D g=(Graphics2D)target.create();
        try {
            double p=clamp(t/(double)duration);
            double blast=clamp(t/900.0);
            int radius=(int)(12+58*blast);
            if(blast<1) {
                g.setColor(new Color(255,167,67,(int)(200*(1-blast))));
                g.drawOval(x-radius,y-radius,radius*2,radius*2);
                int core=(int)(20*(1-blast));
                g.setColor(new Color(255,240,180,(int)(235*(1-blast))));
                g.fillRect(x-core,y-core,core*2,core*2);
            }
            for(int i=0;i<38;i++) {
                double a=i*2.399963;
                double d=(12+i%7*7)*(1+2.4*p);
                int xx=(int)(x+Math.cos(a)*d), yy=(int)(y+Math.sin(a)*d+24*p*p);
                int alpha=(int)(220*(1-p));
                g.setColor(i%3==0?new Color(150,136,145,alpha):new Color(255,95+i%5*27,54,alpha));
                int s=2+i%4;
                g.fillRect(xx,yy,s,s);
            }
        } finally { g.dispose(); }
    }
}
