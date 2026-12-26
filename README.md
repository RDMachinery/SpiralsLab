# Spirals Lab and Bags Lab

**Two programs about how life might have got started, and what kept the cheats out.**

![Nine kinds of molecule in spirals, sweeping out a hundred cheats](images/spirals.gif)

Nine kinds of molecule, each helping the next one round to copy itself. Nobody tells them to form spirals. The white ones are cheats, which take help and give none. In this dish the spirals sweep them out.

## Running them

You need Java 17 or later. There is nothing to install or build.

```
java SpiralsLab.java
java BagsLab.java
```

## The puzzle

![The same message as one long molecule, and as nine short ones](images/puzzle.png)

The first molecules to copy themselves would have made mistakes. In 1971 Manfred Eigen showed that this puts a limit on their length: any longer, and mistakes pile up faster than selection can clear them away. To copy better, a molecule needs machinery, and the instructions for machinery are long.

One way out is to share the message among several short molecules. Here, 2% of letters are copied wrongly. One molecule of 180 letters turns to noise. The same 180 letters in nine short molecules stay readable.

But the nine are rivals, so something has to hold them together. That is what the rest of this is about.

## Spirals Lab

Eigen and Peter Schuster suggested a ring, the hypercycle, in which each kind helps the next. In 1991 Maarten Boerlijst and Paulien Hogeweg put it on a surface, and got spirals. This is their model, with their numbers.

![Rings of two to nine kinds, on a surface and stirred, with and without cheats](images/spirals-experiment.png)

- **Stir it,** and a ring of five or more falls apart without any help from cheats.
- **On a surface,** every size of ring holds together.
- **Add a hundred cheats,** and rings of seven or more still hold. A few cheats often manage to dig in and stay.

But bad copying wouldn't make cheats just once. It would go on making them, everywhere.

![What happens when cheats keep turning up](images/spirals-slips.png)

Then it's a different story. Cheats that take as much help as an honest molecule brought down two rings out of three when 1 copy in 10,000 was a cheat, and all of them at 1 in 1,000.

You can click on the dish to drop in cheats of your own, or tick a box to stir it.

## Bags Lab

![A hundred and forty-four bags of molecules](images/bags-window.png)

Here the molecules live in bags. A bag with every kind in it grows quickly. When it is full it divides, its molecules go either way at random, and one half pushes out another bag. A bag spoiled by cheats grows slowly and is soon replaced.

![Which bags work, for each size and each way of helping](images/bag-size.png)

- **Bags don't save the ring of nine.** It swings from boom to crash and is gone within 11 generations, with no cheats at all.
- **They make it unnecessary.** Inside a bag, every kind can help every other, because they all depend on the same bag.
- **More kinds need bigger bags,** or one of them gets left out when the bag divides.

![Cheats in bags, and in one open pot](images/bags-cheats.png)

## Side by side

The highest rate of cheating at which all three runs of nine kinds lasted, out of the five rates tried. Both programs use about 72,000 molecules, for about 2,000 generations.

| How much help the cheats take | Spirals (ring) | Bags (all help all) |
|---|---|---|
| Half the usual | 1 in 1,000 | 1 in 20, the most tried |
| The usual | 1 in 100,000 | 1 in 100 |
| Twice the usual | 1 in 100,000 | 1 in 1,000 |

In one open pot, with no bags, cheats that took twice the help won every time, within 60 generations.

## How far to trust this

- **It isn't a like-for-like test.** The spirals have a ring and the bags don't, because the ring of nine won't work in a bag.
- **Three runs of each is not many.**
- **The number of bags matters.** With greedy cheats at 1 copy in 1,000, six runs out of six lasted 600 generations with 250 bags. With 144 bags two did, and with 70 none did.
- **Why the spirals give way is a guess.** It is probably because cheats turn up in the middles, where nothing sweeps them out.
- **The bags come free.** The program doesn't explain where they come from, or what makes them divide.
- **What's mine and what isn't.** The spirals follow the published model, and turn once in about 113 steps, where the paper gives 110. The slips in copying, and the rules for the bags, are this project's own simple versions.

To check the models:

```
java SpiralsLab.java --test
java BagsLab.java --test
```

## Is it new?

The ideas aren't. The limit on length, the ring, the spirals and the bags are all other people's work, and so is the discovery that bags can do without a ring. This lets you see them next to each other.

- M. Eigen, "Selforganization of matter and the evolution of biological macromolecules", *Naturwissenschaften*, 1971.
- M. Eigen and P. Schuster, "The hypercycle: a principle of natural self-organization", *Naturwissenschaften*, 1977.
- E. Szathmáry and L. Demeter, "Group selection of early replicators and the origin of life", *Journal of Theoretical Biology*, 1987.
- M. Boerlijst and P. Hogeweg, ["Spiral wave structure in pre-biotic evolution: hypercycles stable against parasites"](https://tbb.bio.uu.nl/pdf/Boerlijst.pd91-48.pdf), *Physica D*, 1991.

By Mario Gianota, with Claude.
