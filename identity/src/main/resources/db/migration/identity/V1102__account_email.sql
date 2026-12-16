-- Cuentas que se registran con su correo. La contraseña vive solo en Cognito.
--
-- El correo es opcional: los usuarios que crea el aprovisionador entran con su id y no lo tienen. Se guarda
-- en minúsculas y es único.
ALTER TABLE identity.user_account ADD COLUMN email VARCHAR(254);
ALTER TABLE identity.user_account ADD CONSTRAINT user_account_email_unique UNIQUE (email);

-- Registro pendiente de confirmar. Un correo puede tener varios: cada intento lleva su propio id, así quien
-- escribe el correo de otra persona no estorba ni hereda el registro de su dueño.
CREATE TABLE identity.sign_up (
    id           VARCHAR(100)             PRIMARY KEY,
    email        VARCHAR(254)             NOT NULL,
    requested_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX sign_up_email ON identity.sign_up (email);
