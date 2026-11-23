package ma.ensam.gestioncentre.service;

import ma.ensam.gestioncentre.dao.CoursDAO;
import ma.ensam.gestioncentre.dao.EnseignantDAO;
import ma.ensam.gestioncentre.dao.MatiereDAO;
import ma.ensam.gestioncentre.model.Cours;
import ma.ensam.gestioncentre.model.Enseignant;
import ma.ensam.gestioncentre.model.Matiere;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Faux DAO en mémoire (aucun accès à MySQL) pour les tests de la partie 3. */
final class Part3Fakes {

    private Part3Fakes() {
    }

    // ------------------------------------------------------------------

    static class FakeMatiereDAO extends MatiereDAO {

        final List<Matiere> data = new ArrayList<>();
        int nextId = 1;
        boolean hasDependencies = false;

        @Override
        public int insert(Matiere matiere) {
            matiere.setId(nextId++);
            data.add(matiere);
            return matiere.getId();
        }

        @Override
        public Optional<Matiere> findById(int id) {
            return data.stream().filter(m -> m.getId() == id).findFirst();
        }

        @Override
        public void update(Matiere matiere) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == matiere.getId()) {
                    data.set(i, matiere);
                    return;
                }
            }
        }

        @Override
        public void delete(int id) {
            data.removeIf(m -> m.getId() == id);
        }

        @Override
        public boolean existsByNom(String nom) {
            return data.stream().anyMatch(m -> m.getNom().equalsIgnoreCase(nom));
        }

        @Override
        public boolean existsByNomExcluding(String nom, int matiereId) {
            return data.stream()
                    .anyMatch(m -> m.getId() != matiereId && m.getNom().equalsIgnoreCase(nom));
        }

        @Override
        public boolean hasDependencies(int matiereId) {
            return hasDependencies;
        }
    }

    // ------------------------------------------------------------------

    static class FakeEnseignantDAO extends EnseignantDAO {

        final List<Enseignant> data = new ArrayList<>();
        // enseignantId -> ids des matières qu'il peut enseigner
        final Map<Integer, Set<Integer>> links = new HashMap<>();
        final FakeMatiereDAO matieres;
        int nextId = 1;
        boolean hasDependencies = false;

        FakeEnseignantDAO(FakeMatiereDAO matieres) {
            this.matieres = matieres;
        }

        @Override
        public int insert(Enseignant enseignant) {
            enseignant.setId(nextId++);
            data.add(enseignant);
            return enseignant.getId();
        }

        @Override
        public Optional<Enseignant> findById(int id) {
            return data.stream().filter(e -> e.getId() == id).findFirst();
        }

        @Override
        public void update(Enseignant enseignant) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == enseignant.getId()) {
                    data.set(i, enseignant);
                    return;
                }
            }
        }

        @Override
        public void delete(int id) {
            data.removeIf(e -> e.getId() == id);
            links.remove(id);
        }

        @Override
        public boolean existsByEmail(String email) {
            return data.stream()
                    .anyMatch(e -> e.getEmail() != null && e.getEmail().equalsIgnoreCase(email));
        }

        @Override
        public boolean existsByEmailExcluding(String email, int enseignantId) {
            return data.stream()
                    .anyMatch(e -> e.getId() != enseignantId
                            && e.getEmail() != null
                            && e.getEmail().equalsIgnoreCase(email));
        }

        @Override
        public boolean hasDependencies(int enseignantId) {
            return hasDependencies;
        }

        @Override
        public boolean teachesMatiere(int enseignantId, int matiereId) {
            return links.getOrDefault(enseignantId, Set.of()).contains(matiereId);
        }

        @Override
        public List<Matiere> findMatieresByEnseignantId(int enseignantId) {
            return links.getOrDefault(enseignantId, Set.of()).stream()
                    .map(matieres::findById)
                    .flatMap(Optional::stream)
                    .toList();
        }

        @Override
        public List<Enseignant> findByMatiereId(int matiereId) {
            return data.stream()
                    .filter(e -> teachesMatiere(e.getId(), matiereId))
                    .toList();
        }

        @Override
        public void replaceMatieres(int enseignantId, List<Integer> matiereIds) {
            links.put(enseignantId, new LinkedHashSet<>(matiereIds));
        }
    }

    // ------------------------------------------------------------------

    static class FakeCoursDAO extends CoursDAO {

        final List<Cours> data = new ArrayList<>();
        int nextId = 1;
        boolean hasDependencies = false;

        @Override
        public int insert(Cours cours) {
            cours.setId(nextId++);
            data.add(cours);
            return cours.getId();
        }

        @Override
        public Optional<Cours> findById(int id) {
            return data.stream().filter(c -> c.getId() == id).findFirst();
        }

        @Override
        public void update(Cours cours) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).getId() == cours.getId()) {
                    data.set(i, cours);
                    return;
                }
            }
        }

        @Override
        public void delete(int id) {
            data.removeIf(c -> c.getId() == id);
        }

        @Override
        public boolean existsByIntituleAndEnseignant(String intitule, int enseignantId) {
            return data.stream().anyMatch(c ->
                    c.getEnseignantId() == enseignantId
                            && c.getIntitule().equalsIgnoreCase(intitule));
        }

        @Override
        public boolean existsByIntituleAndEnseignantExcluding(String intitule,
                                                              int enseignantId,
                                                              int coursId) {
            return data.stream().anyMatch(c ->
                    c.getId() != coursId
                            && c.getEnseignantId() == enseignantId
                            && c.getIntitule().equalsIgnoreCase(intitule));
        }

        @Override
        public boolean existsByEnseignantAndMatiere(int enseignantId, int matiereId) {
            return data.stream().anyMatch(c ->
                    c.getEnseignantId() == enseignantId && c.getMatiereId() == matiereId);
        }

        @Override
        public boolean hasDependencies(int coursId) {
            return hasDependencies;
        }
    }
}