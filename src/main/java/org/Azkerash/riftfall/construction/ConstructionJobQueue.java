package org.Azkerash.riftfall.construction;

import net.minecraft.nbt.*;

import java.util.*;

/** Persisted job scheduling policy. Domain state is opaque and survives reassignment unchanged. */
public final class ConstructionJobQueue {
    public static final int CREW_LIMIT = 2;
    public static final int PRODUCTION = 800, REPAIR = 600, CIVIC = 300;

    private static CompoundTag jobs(CompoundTag board) {
        if (!board.contains("Jobs")) board.put("Jobs", new CompoundTag());
        return board.getCompound("Jobs");
    }

    private static CompoundTag assignments(CompoundTag board) {
        if (!board.contains("Assignments")) board.put("Assignments", new CompoundTag());
        return board.getCompound("Assignments");
    }

    public static void enqueue(
            CompoundTag board,
            String key,
            CompoundTag state,
            int priority,
            UUID owner,
            boolean workshop) {
        if (key.isBlank()) throw new IllegalArgumentException("A job requires a stable key");
        var jobs = jobs(board);
        if (jobs.contains(key)) {
            jobs.getCompound(key).putInt("Priority", priority);
            return;
        }
        var job = new CompoundTag();
        job.put("State", state.copy());
        job.putInt("Priority", priority);
        job.putBoolean("Workshop", workshop);
        if (owner != null) job.putUUID("Owner", owner);
        job.putLong("Sequence", board.getLong("Sequence"));
        board.putLong("Sequence", board.getLong("Sequence") + 1);
        job.putString("Status", "queued");
        jobs.put(key, job);
    }

    public static Set<String> keys(CompoundTag board) {
        return Set.copyOf(jobs(board).getAllKeys());
    }

    public static void blocked(CompoundTag board, String key, boolean blocked) {
        jobs(board).getCompound(key).putBoolean("Blocked", blocked);
    }

    public static void configure(
            CompoundTag board, String key, int priority, UUID owner, boolean workshop) {
        var job = jobs(board).getCompound(key);
        job.putInt("Priority", priority);
        job.putBoolean("Workshop", workshop);
        if (owner == null) job.remove("Owner");
        else job.putUUID("Owner", owner);
    }

    public static CompoundTag state(CompoundTag board, String key) {
        return jobs(board).getCompound(key).getCompound("State");
    }

    public static Set<UUID> crew(CompoundTag board, String key) {
        var result = new HashSet<UUID>();
        for (var tag : jobs(board).getCompound(key).getList("Crew", Tag.TAG_STRING)) {
            try {
                result.add(UUID.fromString(tag.getAsString()));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Set.copyOf(result);
    }

    private static void crew(CompoundTag board, String key, Set<UUID> workers) {
        var list = new ListTag();
        workers.stream().sorted().forEach(id -> list.add(StringTag.valueOf(id.toString())));
        var job = jobs(board).getCompound(key);
        job.put("Crew", list);
        if (!job.getBoolean("Done"))
            job.putString("Status", workers.isEmpty() ? "paused" : "active");
    }

    public static String assigned(CompoundTag board, UUID worker) {
        return assignments(board).getString(worker.toString());
    }

    private static boolean ownWorkshop(CompoundTag job, UUID worker) {
        return job.getBoolean("Workshop")
                && job.hasUUID("Owner")
                && job.getUUID("Owner").equals(worker);
    }

    private static int priority(CompoundTag job, UUID worker) {
        return ownWorkshop(job, worker) ? 10000 : Math.clamp(job.getInt("Priority"), 0, 9000);
    }

    public static String assign(CompoundTag board, UUID worker, boolean hasWorkshop) {
        var jobs = jobs(board);
        String current = assigned(board, worker), best = "";
        int score = Integer.MIN_VALUE;
        long sequence = Long.MAX_VALUE;
        for (String key : jobs.getAllKeys()) {
            var job = jobs.getCompound(key);
            var workers = crew(board, key);
            if (job.getBoolean("Done")
                    || job.getBoolean("Blocked")
                    || !hasWorkshop && !ownWorkshop(job, worker)
                    || workers.size() >= CREW_LIMIT && !workers.contains(worker)) continue;
            int p = priority(job, worker);
            long age = job.getLong("Sequence");
            if (p > score
                    || p == score
                            && (key.equals(current) || !best.equals(current) && age < sequence)) {
                best = key;
                score = p;
                sequence = age;
            }
        }
        if (best.equals(current)) return best;
        release(board, worker);
        if (!best.isEmpty()) {
            var workers = new HashSet<>(crew(board, best));
            workers.add(worker);
            crew(board, best, workers);
            assignments(board).putString(worker.toString(), best);
        }
        return best;
    }

    public static void release(CompoundTag board, UUID worker) {
        String key = assigned(board, worker);
        assignments(board).remove(worker.toString());
        if (key.isEmpty() || !jobs(board).contains(key)) return;
        var workers = new HashSet<>(crew(board, key));
        workers.remove(worker);
        crew(board, key, workers);
    }

    public static void complete(CompoundTag board, String key) {
        var job = jobs(board).getCompound(key);
        if (job.isEmpty()) return;
        for (UUID worker : crew(board, key)) release(board, worker);
        job.putBoolean("Done", true);
        job.putString("Status", "complete");
    }

    private ConstructionJobQueue() {}
}
