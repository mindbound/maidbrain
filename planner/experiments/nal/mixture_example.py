#!/usr/bin/env python3
"""Two small checks for the post-mortem (planner/nal-post-mortem.md). No scene is read.

    python3 mixture_example.py

1. NAL's expectation e = c (f - 1/2) + 1/2 with c = w / (w + k) equals (w+ + k/2) / (w + k); for k = 1 that is the
   Krichevsky-Trofimov estimator (the posterior mean under a Beta(1/2, 1/2) prior).
2. One cue, "empty hands", learned on shots as 0 makers of 16 (the count in planner/nal-degrees-plan.md). What is
   expected of an empty-handed creature when the sound is of a new kind, by
     - the most confident rule (NAL's choice rule),
     - NAL's revision of the general rule with a rule for the new kind,
     - a Bayesian mixture of "kinds share one rate" and "each kind has its own rate" (context-tree weighting's
       one-level case, both structures at prior weight 1/2),
   after n cases of the new kind in which the maker did have empty hands.
"""
from fractions import Fraction as F

K = 1


def truth(pos, n):
    return (F(pos, n) if n else F(1, 2)), F(n, n + K)


def expectation(f, c):
    return c * (f - F(1, 2)) + F(1, 2)


def kt(pos, n):
    return F(2 * pos + 1, 2 * (n + 1))


def kt_sequence(ones, zeros_before):
    """Probability KT gives to `ones` ones in a row after `zeros_before` zeros."""
    p = F(1)
    for i in range(ones):
        p *= F(2 * i + 1, 2 * (zeros_before + i + 1))
    return p


for pos, n in ((0, 16), (36, 42), (42, 45), (0, 0), (5, 5)):
    f, c = truth(pos, n)
    assert expectation(f, c) == F(2 * pos + K, 2 * (n + K)) == kt(pos, n), (pos, n)
print("1. e = (w+ + k/2) / (w + k); with k = 1 it is the KT estimator: holds on the counts tried")

print("2. expected of an empty-handed creature at a new kind of sound, after n cases of that kind (maker: empty hands)")
print("   n   most confident rule   revised (pooled counts)   mixture   [weight of 'own rate']")
for n in (0, 1, 2, 5, 10):
    general = truth(0 + n, 16 + n)            # one rule over all kinds: the choice rule's and revision's general rule
    own = truth(n, n)                         # a rule for the new kind alone
    # the choice rule: of the rules that apply, the one whose conclusion is most confident (max(f, 1 - f) * c)
    best = max((general, own), key=lambda t: max(t[0], 1 - t[0]) * t[1])
    chosen = expectation(*best)
    pooled = kt(n, 16 + n)                    # revision adds the counts up: the same as one shared rate
    shared = kt_sequence(n, 16)               # what "one rate for all kinds" gave the n new cases
    apart = kt_sequence(n, 0)                 # what "a rate of its own" gave them
    w = apart / (apart + shared)
    mixed = w * kt(n, n) + (1 - w) * kt(n, 16 + n)
    print("  %2d   %.3f                 %.3f                     %.3f     [%.3f]" % (n, chosen, pooled, mixed, w))
