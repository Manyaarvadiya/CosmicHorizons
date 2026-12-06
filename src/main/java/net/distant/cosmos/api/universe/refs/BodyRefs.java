package net.distant.cosmos.api.universe.refs;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.sky.SkyBody;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BodyRefs {

    public enum Policy { CHILDREN, ORPHAN_TO_ROOT }

    public enum Kind { PARENT, SKY_BODY }

    public record Ref(Kind kind, String owner, int index) {}

    public record Dangling(Ref ref, String target) {}

    public record Removal(List<Body> removed, List<Ref> fixed) {}

    private BodyRefs() {}

    public static boolean isRoot(StarScape starScape, Body body) {
        return !body.hasParent() || body.parent.equals(starScape.key());
    }

    public static List<Ref> find(StarScape starScape, String path) {
        List<Ref> output = new ArrayList<>();
        for (Body second : starScape.all()) {
            if (path.equals(second.parent)) output.add(new Ref(Kind.PARENT, second.path, -1));
            if(second.sky == null) continue;
            for (int i = 0; i < second.sky.bodies.size(); i++) {
                if (path.equals(second.sky.bodies.get(i).objectPath)) output.add(new Ref(Kind.SKY_BODY, second.path, i));
            }
        }
        return output;
    }

    public static boolean rename(StarScape starScape, Body body, String newPath) {
        String oldPath = body.path;
        if(newPath == null || newPath.isEmpty() || newPath.equals(oldPath) || starScape.has(newPath)) return false;

        for (Body second : starScape.all()) {
            if (oldPath.equals(second.parent)) second.parent = newPath;
            if(second.sky == null) continue;
            for(SkyBody skyBody : second.sky.bodies) {
                if (oldPath.equals(skyBody.objectPath)) skyBody.objectPath = newPath;
            }
        }

        starScape.remove(oldPath);
        body.path = newPath;
        starScape.put(body);
        return true;
    }

    public static Removal remove(StarScape starScape, Body body, Policy policy) {
        List<Ref> fixed = new ArrayList<>();
        List<Body> removed = new ArrayList<>();
        Set<String> gone = new LinkedHashSet<>();
        if (policy == Policy.CHILDREN) {
            for (Body second : subtree(starScape, body.path)){
                removed.add(second);
                gone.add(second.path);
            }
        } else {
            removed.add(body);
            gone.add(body.path);
            for(Body child : starScape.children(body.path)) {
                child.parent = starScape.key();
                fixed.add(new Ref(Kind.PARENT, child.path, -1));
            }
        }
        if (removed.isEmpty()) return new Removal(removed, fixed);

        for(String path : gone) starScape.remove(path);
        for (Body second : starScape.all()) {
            if(second.sky == null) continue;
            for(int i = second.sky.bodies.size() - 1; i >= 0; i--) {
                if(!gone.contains(second.sky.bodies.get(i).objectPath)) continue;
                second.sky.bodies.remove(i);
                fixed.add(new Ref(Kind.SKY_BODY, second.path, i));
            }
        }
        return new Removal(removed, fixed);
    }

    public static boolean reparent(StarScape starScape, Body body, String newParent) {
        String parent = newParent == null || newParent.isEmpty() ? starScape.key() : newParent;
        boolean top = parent.equals(starScape.key());
        if (!top && (!starScape.has(parent) || contains(subtree(starScape, body.path), parent))) return false;
        if(parent.equals(body.parent)) return false;
        body.parent = parent;
        return true;
    }

    public static List<Body> subtree(StarScape starScape, String path){
        List<Body> output = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Deque<String> todo = new ArrayDeque<>();
        if (starScape.has(path)) todo.add(path);
        while (!todo.isEmpty()) {
            String bodyPath = todo.poll();
            if (!seen.add(bodyPath)) continue;
            output.add(starScape.get(bodyPath));
            for (Body childBody : starScape.children(bodyPath)) todo.add(childBody.path);
        }
        return output;
    }

    private static boolean contains(List<Body> bodies, String path){
        for (Body second : bodies) {
            if (second.path.equals(path)) return true;
        }
        return false;
    }

    public static List<Dangling> dangling(StarScape starScape){
        List<Dangling> output = new ArrayList<>();
        for (Body second : starScape.all()) {
            if (!isRoot(starScape, second) && !starScape.has(second.parent)) output.add(new Dangling(new Ref(Kind.PARENT, second.path, -1), second.parent));
            if(second.sky == null) continue;
            for (int i = 0; i < second.sky.bodies.size(); i++) {
                String target = second.sky.bodies.get(i).objectPath;
                if (target != null && !starScape.has(target)) output.add(new Dangling(new Ref(Kind.SKY_BODY, second.path, i), target));
            }
        }
        return output;
    }

    public static List<List<String>> cycles(StarScape starScape) {
        List<List<String>> output = new ArrayList<>();
        Set<String> done = new HashSet<>();
        for(Body start : starScape.all()) {
            List<String> chain = new ArrayList<>();
            Body walkingBody = start;
            while(walkingBody != null && !done.contains(walkingBody.path)) {
                int hit = chain.indexOf(walkingBody.path);
                if (hit >= 0) {
                    output.add(new ArrayList<>(chain.subList(hit, chain.size())));
                    break;
                }
                chain.add(walkingBody.path);
                walkingBody = isRoot(starScape, walkingBody) ? null : starScape.get(walkingBody.parent);
            }
            done.addAll(chain);
        }
        return output;
    }

    public static List<Body> lost(StarScape starScape) {
        Map<String, List<Body>> kids=new HashMap<>();
        Deque<Body> todo = new ArrayDeque<>();
        for (Body second : starScape.all()) {
            if (isRoot(starScape, second)) todo.add(second);
            else if(starScape.has(second.parent)) kids.computeIfAbsent(second.parent, k -> new ArrayList<>()).add(second);
        }

        Set<String> reached = new HashSet<>();
        while (!todo.isEmpty()) {
            Body second = todo.pop();
            if(!reached.add(second.path)) continue;
            todo.addAll(kids.getOrDefault(second.path, List.of()));
        }

        List<Body> output = new ArrayList<>();
        for (Body second : starScape.all()) {
            if (!reached.contains(second.path)) output.add(second);
        }
        return output;
    }
}
