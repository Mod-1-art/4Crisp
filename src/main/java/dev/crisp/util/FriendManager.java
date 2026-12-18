package dev.crisp.util;
import java.util.HashSet;
import java.util.Set;
public class FriendManager {
    private final Set<String> friends = new HashSet<>();
    public void add(String name)    { friends.add(name); }
    public void remove(String name) { friends.remove(name); }
    public boolean isFriend(String name) { return friends.contains(name); }
    public Set<String> getAll() { return friends; }
}
