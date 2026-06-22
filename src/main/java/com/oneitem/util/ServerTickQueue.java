package com.oneitem.util;

import com.oneitem.OneItemMod;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;

public final class ServerTickQueue {
   private static final ConcurrentLinkedQueue<ServerTickQueue.Task> TASKS = new ConcurrentLinkedQueue<>();

   private ServerTickQueue() {
   }

   public static void register() {
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (!TASKS.isEmpty()) {
            List<ServerTickQueue.Task> ready = new ArrayList<>();
            Iterator<ServerTickQueue.Task> it = TASKS.iterator();

            while (it.hasNext()) {
               ServerTickQueue.Task t = it.next();
               t.delayTicks--;
               if (t.delayTicks <= 0) {
                  ready.add(t);
                  it.remove();
               }
            }

            for (ServerTickQueue.Task t : ready) {
               try {
                  t.action.run();
               } catch (Throwable e) {
                  OneItemMod.LOGGER.error("Scheduled task threw", e);
               }
            }
         }
      });
   }

   public static void schedule(int delayTicks, Runnable action) {
      TASKS.add(new ServerTickQueue.Task(Math.max(0, delayTicks), action));
   }

   private static final class Task {
      int delayTicks;
      final Runnable action;

      Task(int delayTicks, Runnable action) {
         this.delayTicks = delayTicks;
         this.action = action;
      }
   }
}
