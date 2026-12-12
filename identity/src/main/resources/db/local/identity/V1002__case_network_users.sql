-- Red del caso de negocio (RedSalud Andina): 14 centros rurales con un médico cada uno, 9 especialistas
-- itinerantes, 2 gestores de red, 1 auditor y 10 pacientes. Completa los perfiles de ejemplo de V1000 y V1001
-- (med-1, esp-1, pac-1, admin-1). Los ids coinciden con los usernames del pool de Cognito que crea
-- tools/cognito-provisioner; una prueba de ese módulo verifica que ambos catálogos no se separen.

-- Médicos rurales: uno por centro (centro-a ya tiene a med-1).
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-2', 'RURAL_DOCTOR', 'centro-b', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-3', 'RURAL_DOCTOR', 'centro-c', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-4', 'RURAL_DOCTOR', 'centro-d', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-5', 'RURAL_DOCTOR', 'centro-e', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-6', 'RURAL_DOCTOR', 'centro-f', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-7', 'RURAL_DOCTOR', 'centro-g', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-8', 'RURAL_DOCTOR', 'centro-h', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-9', 'RURAL_DOCTOR', 'centro-i', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-10', 'RURAL_DOCTOR', 'centro-j', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-11', 'RURAL_DOCTOR', 'centro-k', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-12', 'RURAL_DOCTOR', 'centro-l', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-13', 'RURAL_DOCTOR', 'centro-m', NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('med-14', 'RURAL_DOCTOR', 'centro-n', NULL);

-- Especialistas itinerantes: uno por especialidad (Cardiología ya la cubre esp-1).
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-2', 'SPECIALIST', NULL, 'Pediatría');
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-3', 'SPECIALIST', NULL, 'Ginecología y obstetricia');
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-4', 'SPECIALIST', NULL, 'Medicina interna');
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-5', 'SPECIALIST', NULL, 'Dermatología');
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-6', 'SPECIALIST', NULL, 'Psiquiatría');
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-7', 'SPECIALIST', NULL, 'Neurología');
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-8', 'SPECIALIST', NULL, 'Endocrinología');
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('esp-9', 'SPECIALIST', NULL, 'Ortopedia y traumatología');

-- Pacientes.
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-2', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-3', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-4', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-5', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-6', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-7', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-8', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-9', 'PATIENT', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('pac-10', 'PATIENT', NULL, NULL);

-- Gestión de la red (RF-07, RF-10) y auditoría (RF-08): sin acceso clínico.
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('ges-1', 'NETWORK_MANAGER', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('ges-2', 'NETWORK_MANAGER', NULL, NULL);
INSERT INTO identity.user_account (id, role, center_id, specialty) VALUES ('aud-1', 'AUDITOR', NULL, NULL);

-- Relaciones de atención: cada médico rural atiende al paciente de su mismo número y cada especialista
-- recibió la interconsulta de ese paciente. Sin relación, la política de identity niega el acceso.
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-2', 'pac-2');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-3', 'pac-3');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-4', 'pac-4');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-5', 'pac-5');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-6', 'pac-6');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-7', 'pac-7');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-8', 'pac-8');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-9', 'pac-9');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('med-10', 'pac-10');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-2', 'pac-2');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-3', 'pac-3');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-4', 'pac-4');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-5', 'pac-5');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-6', 'pac-6');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-7', 'pac-7');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-8', 'pac-8');
INSERT INTO identity.related_patient (user_id, patient_id) VALUES ('esp-9', 'pac-9');
