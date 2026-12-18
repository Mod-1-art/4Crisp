package dev.crisp.event.impl;
import dev.crisp.event.Event;
import net.minecraft.network.packet.Packet;
public class EventPacket extends Event {
    public enum Direction { SEND, RECEIVE }
    private Packet<?> packet;
    private final Direction direction;
    public EventPacket(Packet<?> packet, Direction dir) { super(true); this.packet = packet; this.direction = dir; }
    public Packet<?> getPacket() { return packet; }
    public Direction getDirection() { return direction; }
    public void setPacket(Packet<?> p) { this.packet = p; }
}
