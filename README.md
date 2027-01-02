# Enguage: Deterministic AI

Enguage is a  _Turing Complete_  speech interpreter,
so you can compute with _ideas_.
It implements a deterministic model of language,
[Speech Act theory](https://en.wikipedia.org/wiki/Speech_act), devised by the
[Ordinary Language Philosophy](https://en.wikipedia.org/wiki/Ordinary_language_philosophy)
at Oxford, in the 1950s.
This echoes
[Alan Turing's computational model of 1936](https://en.wikipedia.org/wiki/Turing_machine).

[Enguage Installation](doc/install.md)

The phrase  _Deterministic AI_ , however, seems a contradiction in terms?
AI, when considering language,
generally means generative text spewing from large language models (LLMs) which
work on compute-intensive probabilistic technology.
Then, how can AI be deterministic, when probability ≠ determinism?
Turning up the power seems to be the theory.

The term _Artificial Intelligence_ has been used since the 1950s;
however, the contention here is that it is an umbrella term for several techniques; it is too vague.
We must seek an objective definition.

- The word _artificial_, in this context, is a synonym of _not human_.
Because reasoning with negatives is meddling in sophistry
(compare "this sentence has five words" against "the sentence is false")
it may be better to use a positive term.
Thus, _machine_ is preferable as it reasonably suggests that a machine which will represent what we seek and not, say, plastic bags.

- The word _intelligence_ is, as Turing originally noted, subjective: it requires human judgement.
We define _concepts_ by the statements that can be made about them.
Thus we _understand_ concepts which are composed of, and constructed by, ideas.

So, we should use the term Machine Understanding as a deterministic objective for processing ideas.

## Machine Understanding vs. Generative Text LLM

Human understanding is taken to be the _effective sharing, and use, of ideas_:
the _assimilation_ of ideas.
Understanding is not the generation of plausible language,
but the effective assimilation and use of ideas.

An idea expresses further potential: a future or an alternative past.
While an idea may be used to describe the patent for a better mousetrap,
it may be as simple as "_I want a coffee_",
which may be the response to "_Let's go and get a coffee_".
So, for someone to use a concept,
the repertoire of ideas surrounding it must be conveyed,
and this conveyance must be _effective_,
i.e. not simply the transferral of a rhetorical device,
but the complete idea: what an idea implies.

While we can talk about both of the above terms,
the understanding of generative text is a very shallow
because
even the experts say that they don't know how they work.
They cannot say what it will imply.
So, Machine Understanding is taken to be the
_conveyance of ideas to, and their subsequent use to interact with, a machine_.
Ideas can be created, and shared, within the machine, by saying:
"i can say ...", and, "where _X_ is a variable";
and then, meaning can be added by saying: "this implies ...".
As a description of language, this is sometimes termed "meta-language".

## Unifying Speech and Computation

As a speech interpreter, Enguage allows users to execute speech utterances,
in a similar way to functional programming languages.
Rather than there being an extensible high-level language translated into a limited machine code,
each utterance is its own machine code instruction.
For example, a [factorial function](etc/rpts/maths/the-of-is-%2Bwhat_is_the-.txt) 
can be represented through (meta-)speech by specifying:

- "The factorial of 1 is 1", and,
- "The factorial of N is N times the factorial of N minus 1".

When asked, "what is the factorial of 6?",
Enguage will choose the most appropriate of these recursing and halting interpretations;
thus, supporting the notion of loops. It also supports the conditional operation of implications,
as found in the [need](etc/concepts/n/need~.txt) concept:
```
    On "i need a coffee":
        does a coffee exist in my needs list;
        if so, reply "yes, i know";
        add a coffee to my needs list;
        reply "okay, you need a coffee".
```
Every utterance:

+ enacts its implications, 
+ returns a formatted answer (a _reply_), and,
+ a _felicity_: a reaction to the utterance:
  - This is given in the called function as the okay/yes or sorry/no reply prefixes.
  - It is used by the calling function by the _if so_ and _if not_ conditional prefixes.

Because this mediation is the processing of speech,
computing becomes directly accessible and algorithms become transparent;
the arbitrary transformation of utterances reduces the reliance on written software and,
ultimately, screens and keyboards.

Finally, the idea of Enguage being Turing Complete is that is is self-definable:
a Turing Complete system can define a Turing Complete system.
It is [autopoietic](https://en.wikipedia.org/wiki/Autopoiesis).
Similarly, speech is defined in speech by saying "I can say ... " followed by "this implies ...".

### Use Enguage

Read [this](doc/contributing.md) to start contributing to Enguage!
See [examples](doc/examples.md).

[Applying this Philosophy](doc/philosophy.md)

[The Prinicples of Enguage](doc/principles.md)

For further examples of repertoires, see in the repo:  __etc/rpts/__  and  __etc/concepts/__  directory.

Perhaps, the most complete concept is need~.txt,
but other examples include meeting.txt which is both a temporal and spatial concept.

Happy talking!

> martin@wheatman.net

If you don’t like it, tell me; if you, do tell others!
