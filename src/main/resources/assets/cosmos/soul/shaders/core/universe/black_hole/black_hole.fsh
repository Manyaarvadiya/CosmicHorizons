// got rid of sky mrt to use additive blending like jamiscus told
#version 330 core
#ifdef COLOR_WARP
#include "cosmos:universe/black_hole/view_warp"
#else
#include "cosmos:universe/black_hole/view_disc"
#endif

void main() {
    renderBlackHole();
}
