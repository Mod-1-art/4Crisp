package dev.crisp.event.impl;
import dev.crisp.event.Event;
public class EventMotion extends Event {
    private double x, y, z, yaw, pitch;
    private boolean onGround;
    private final boolean pre;
    public EventMotion(double x, double y, double z, double yaw, double pitch, boolean onGround, boolean pre) {
        super(true);
        this.x=x; this.y=y; this.z=z; this.yaw=(float)yaw; this.pitch=(float)pitch;
        this.onGround=onGround; this.pre=pre;
    }
    public boolean isPre()       { return pre; }
    public double getX()         { return x; }
    public double getY()         { return y; }
    public double getZ()         { return z; }
    public float  getYaw()       { return (float)yaw; }
    public float  getPitch()     { return (float)pitch; }
    public boolean isOnGround()  { return onGround; }
    public void setX(double x)   { this.x = x; }
    public void setY(double y)   { this.y = y; }
    public void setZ(double z)   { this.z = z; }
    public void setYaw(float y)  { this.yaw = y; }
    public void setPitch(float p){ this.pitch = p; }
    public void setOnGround(boolean g){ this.onGround = g; }
}
