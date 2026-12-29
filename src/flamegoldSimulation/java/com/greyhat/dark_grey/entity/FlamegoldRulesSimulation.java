package com.greyhat.dark_grey.entity;

/** Deterministic acceptance checks for the pure flamegold field rules. */
public final class FlamegoldRulesSimulation {

    private FlamegoldRulesSimulation() {}

    public static void main(String[] args) {
        testExactTwentyPulseSchedule();
        testCircleVsAabbGeometry();
        testScorchRollBoundaries();
        System.out.println("焰金瓶规则模拟通过：20轮、圆形AABB判定、25%概率边界均符合设计");
    }

    private static void testExactTwentyPulseSchedule() {
        int pulseCount = 0;
        if (FlamegoldRules.isPulseTick(0, 10)) {
            fail("生成时不应免费触发第0轮");
        }
        for (int age = 1; age <= 200; age++) {
            if (FlamegoldRules.isPulseTick(age, 10)) {
                pulseCount++;
                if (age < 10 || age > 200) fail("脉冲超出生命周期边界：" + age);
            }
        }
        if (pulseCount != 20) fail("200 Tick 生命周期应精确20轮，实际：" + pulseCount);
        if (!FlamegoldRules.isExpiredAfterPulse(200, 200)) {
            fail("第20轮结算后应到期");
        }
        if (FlamegoldRules.isExpiredAfterPulse(199, 200)) {
            fail("第20轮前不应到期");
        }
    }

    private static void testCircleVsAabbGeometry() {
        if (!FlamegoldRules.intersectsCircleAabb(0.0, 0.0, 4.0, 3.9, 4.6, -0.2, 0.2)) {
            fail("圆内边缘实体未命中");
        }
        if (!FlamegoldRules.intersectsCircleAabb(0.0, 0.0, 4.0, 4.2, 5.0, 0.0, 0.2)) {
            fail("实体AABB切入圆边界时应命中");
        }
        if (FlamegoldRules.intersectsCircleAabb(0.0, 0.0, 4.0, 4.1, 5.0, 4.1, 5.0)) {
            fail("AABB方形查询角落但圆外时误命中");
        }
        if (FlamegoldRules.intersectsCircleAabb(0.0, 0.0, 4.0, 4.1, 5.0, -0.1, 0.1)) {
            fail("圆外且未切入的实体误命中");
        }
    }

    private static void testScorchRollBoundaries() {
        if (!FlamegoldRules.shouldApplyScorch(0.2499F, 0.25F)) {
            fail("低于25%的成功roll应施加灼痕");
        }
        if (FlamegoldRules.shouldApplyScorch(0.25F, 0.25F)) {
            fail("等于25%的roll不应通过严格小于判定");
        }
        if (FlamegoldRules.shouldApplyScorch(0.0F, 0.0F)) {
            fail("0概率不应施加灼痕");
        }
    }

    private static void fail(String message) {
        throw new AssertionError(message);
    }
}
