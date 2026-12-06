package net.distant.cosmos.core.client.render.entity.steelball;

import net.distant.cosmos.core.item.steelball.SteelBallItem;
import net.distant.cosmos.core.item.steelball.SteelBallType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.soul.shade.api.events.light.SoulDynamicLightEvent;
import net.soul.shade.api.shard.Color;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class SteelBallLights {

    private static final float LIGHT_HEIGHT = 0.1875f; // same as the ball center
    private static final float LIGHT_RADIUS = 10f;

    private static final Map<Integer, Integer> pointLightIdsByBallEntityId = new HashMap<>(); // light id per ball entity
    private static final Map<Integer, float[]> lastLightPositionsByBallEntityId = new HashMap<>();
    private static final Map<Integer, SteelBallType> lastBallTypesByBallEntityId = new HashMap<>();

    @SubscribeEvent
    // rebuilds everything when a ball appears or goes, otherwise only updates the ones that moved
    public static void onDynamicLights(SoulDynamicLightEvent dynamicLightEvent) {
        Minecraft minecraft = Minecraft.getInstance();
        List<ItemEntity> balls = findBalls(minecraft);
        if (hasRemovedBalls(minecraft) || hasNewBalls(balls)) {
            rebuildLights(dynamicLightEvent, balls);
        } else {
            updateLights(dynamicLightEvent, balls);
        }
    }

    private static List<ItemEntity> findBalls(Minecraft minecraft) {
        List<ItemEntity> balls = new ArrayList<>();
        if (minecraft.level == null) return balls;

        minecraft.level.entitiesForRendering().forEach(entity -> {
            if(entity instanceof ItemEntity item && item.getItem().getItem() instanceof SteelBallItem) {
                balls.add(item);
            }
        });

        return balls;
    }

    private static boolean hasRemovedBalls(Minecraft minecraft){
        if(minecraft.level == null) return false;

        return pointLightIdsByBallEntityId.keySet().stream().anyMatch(lightEntityId -> {
            Entity entity = minecraft.level.getEntity(lightEntityId);
            return entity == null || entity.isRemoved();
        });
    }

    private static boolean hasNewBalls(List<ItemEntity> balls) {
        return balls.stream().anyMatch(ball -> !pointLightIdsByBallEntityId.containsKey(ball.getId()));
    }

    private static void rebuildLights(SoulDynamicLightEvent dynamicLightEvent, List<ItemEntity> balls) {
        pointLightIdsByBallEntityId.values().forEach(dynamicLightEvent::removePointLight);
        pointLightIdsByBallEntityId.clear();
        lastLightPositionsByBallEntityId.clear();
        lastBallTypesByBallEntityId.clear();

        for(ItemEntity ball : balls) {
            SteelBallType ballType = typeOf(ball);
            Color ballColor = ballType.lightColor;
            float[] ballLightPosition = lightPosition(ball);

            int pointLightId = dynamicLightEvent.addPointLight(ballLightPosition[0], ballLightPosition[1], ballLightPosition[2],
                    ballColor.r(), ballColor.g(), ballColor.b(), LIGHT_RADIUS);

            pointLightIdsByBallEntityId.put(ball.getId(), pointLightId);
            lastLightPositionsByBallEntityId.put(ball.getId(), ballLightPosition);
            lastBallTypesByBallEntityId.put(ball.getId(), ballType);
        }
    }

    private static void updateLights(SoulDynamicLightEvent dynamicLightEvent, List<ItemEntity> balls) {
        for(ItemEntity ball : balls){
            int ballEntityId = ball.getId();
            SteelBallType ballType = typeOf(ball);
            float[] ballLightPosition = lightPosition(ball);

            if (!hasChanged(ballEntityId, ballLightPosition, ballType)) continue;

            Color ballColor = ballType.lightColor;
            dynamicLightEvent.updatePointLight(pointLightIdsByBallEntityId.get(ballEntityId), ballLightPosition[0], ballLightPosition[1], ballLightPosition[2],
                    ballColor.r(), ballColor.g(), ballColor.b(), LIGHT_RADIUS);
            lastLightPositionsByBallEntityId.put(ballEntityId, ballLightPosition);
            lastBallTypesByBallEntityId.put(ballEntityId, ballType);
        }
    }

    private static boolean hasChanged(int ballEntityId, float[] ballLightPosition, SteelBallType ballType) {
        float[] lastLightPosition=lastLightPositionsByBallEntityId.get(ballEntityId);
        if(lastLightPosition == null || lastBallTypesByBallEntityId.get(ballEntityId) != ballType) return true;

        return lastLightPosition[0] != ballLightPosition[0] || lastLightPosition[1] != ballLightPosition[1] || lastLightPosition[2] != ballLightPosition[2];
    }

    private static SteelBallType typeOf(ItemEntity ball) {
        return ((SteelBallItem) ball.getItem().getItem()).getBallType();
    }

    private static float[] lightPosition(ItemEntity ball) {
        return new float[]{(float) ball.getX(), (float) (ball.getY() + LIGHT_HEIGHT), (float) ball.getZ()};
    }
}
