# NARS-GPT: what it shows about a language model and a NARS in one system

Planner's note, 2026-11-28, 20:35. The lead pointed to https://github.com/opennars/NARS-GPT as a source
on how the two parts can serve each other, which is our case: her voice is a language model, and what she
believes would be held with evidence. Read from its source (commit 8aaa19c of 2024-02-01; first commit
2023-05-03; MIT; about 900 lines of Python around ONA). Not run: it needs an OpenAI key.

## How it is built

- **The language model is a channel, in both directions, and nothing else.** Going in, GPT-4 turns a
  sentence into calls of a few fixed forms: `RelationClaim(noun, verb, noun)`,
  `PropertyClaim(noun, "HasProperty", adjective)` and their `Negated...` forms (`Prompts.py`). Code turns
  those into Narsese (`<s --> p>`, `<(s * p) --> v>`). The model never writes Narsese.
- **Every claim gets the same truth value:** (1.0; 0.9), or (0.0; 0.9) when negated
  (`Memory_inject_commands`). The model gives no certainty of its own.
- **Words become terms through embeddings:** a new word is a new atom only if it is less than 0.95 like
  every atom of its kind (`atomCreationThreshold`); otherwise it is the atom it resembles. By default a
  claim is dropped if its nouns are not in the sentence (`notIncluded`), which keeps the model from adding
  what it knows itself; `ImportGPTKnowledge` lifts that.
- **ONA does the inference,** on what is fed to it, and what it derives is copied into a memory kept in
  Python: statement and time to truth value, stamp, use count, last use, embedding (`ProcessInput`).
  Derived statements with compound terms are left out.
- **Events become lasting beliefs outside ONA:** after 3 steps (`eternalizationDistance`) an event's entry
  is replaced by a lasting one whose truth is asked of ONA (`Memory_Eternalize`). The long-term memory is
  the Python side's, bounded by how useful an entry has been.
- **The language model answers, from a view of that memory:** up to 30 entries most like the question (by
  embedding, then by expectation) and the 10 most recent, each as a sentence with `confidence=`, negated
  when the frequency is under 0.5 (`Memory_generate_prompt`). It is told to answer "according to Memory
  and which memory item i", "in a probabilistic sense", using "the minimum involved certainty value", and
  from memory only unless `ConsiderGPTKnowledge` is set. The entries it names are then asked of ONA, which
  raises their use (`Memory_QuestionPriming`).
- **Its own scores,** as stored in the repository (May 2023, GPT-4): 654 of 900 on bAbI's task 16 (basic
  induction) and 339 of 652 on its inference set. The baseline of GPT-4 alone is on another branch, which I
  did not read, so I cannot say how the two compare.

## What we can take from it

1. **The division of labour holds for us:** the model for language, the reasoner for evidence. Neither
   does the other's work. Its one soft spot is the last step: the model reads the entries and combines
   them itself ("the minimum certainty"). Where a number decides, we let the calculus conclude and the
   model only word it, as her worded reports already do.
2. **A narrow schema going in, checked by code.** Three claim forms and a filter did for them what free
   Narsese from a model does not (Gabriel and Wang 2026 keep only the examples whose generated Narsese
   runs to the right label). For her that is a tool her model calls: who or what, which relation, to whom
   or what, negated or not. We can check more than they could: every name must resolve to something she
   knows (a creature in her mind, a place, an item), where they had only embeddings.
3. **What the reasoner gives the model:** beliefs with a certainty and a source, picked by relevance and
   recency, in her context. We have the slot (her context lines) and the retrieval (her journal). What is
   new is the certainty with each line and the instruction to say which belief an answer rests on.
4. **What the model gives the reasoner:** what her master says, as told beliefs; names for things that are
   the same; and, switched on deliberately, what the model knows of the world. This is the lead's third
   source of labels.
5. **The long-term memory is kept outside ONA,** by ONA's own author. That bears on guideline 5 (lasting
   beliefs not decided beforehand): the evidence so far, ours and theirs, is for a store of our own with
   truth values, and ONA at work on events.
6. **What it does not do, and we would need:** every claim of the model's gets the same fixed truth value
   whatever it is about. For us a source should have a record: a belief the model supplied is revised with
   what she later observes, and how often the model's claims held up sets how much the next one counts.
   That is revision between sources of different trust, which NAL has and naive Bayes has not. Nor does it
   ground anything in perception (its sensorimotor part is a separate demo), or check what its words of
   certainty were worth.

## What follows (proposals, none decided)

- A small experiment when labels from the model are wanted: the model labels some of the scene rounds
  from a description of what she perceived; its labels enter with a truth value beside the manifest's, and
  the record says what they were worth.
- The told beliefs as a file (the design note's step 4) take NARS-GPT's shape: statement, truth value,
  source, when, how it has fared.

## Sources

- NARS-GPT, https://github.com/opennars/NARS-GPT (source read at 8aaa19c).
- M. Gabriel and P. Wang, "From Natural Language to Executable Narsese", arXiv 2604.18873 (2026).
