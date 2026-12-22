-- Seed 12 curated interactive mini-scenes (one per real-life situation)
INSERT INTO learning_scene (situation_id, slug, title, level, scene_type, summary, language_code, lines_json) VALUES
(
  (SELECT id FROM learning_situation WHERE slug = 'travel'),
  'airport-last-minute-boarding',
  'Check-in de último minuto en el aeropuerto',
  'B1',
  'DIALOGUE',
  'Dos amigos llegan corriendo a la puerta de embarque usando expresiones reales de viaje.',
  'en',
  '[{"speaker":"Sofia","text":"Did you already check in online? Our flight is about to take off in forty minutes!","translation":"¿Ya te registraste en línea? ¡Nuestro vuelo está por despegar en cuarenta minutos!","highlights":[{"text":"check in","meaningEs":"registrarse (vuelo u hotel)","nuance":"También existe check out al salir del hotel."},{"text":"take off","meaningEs":"despegar (avión)","nuance":"Se usa para aviones y también para quitarse ropa."}]},{"speaker":"Mateo","text":"Yes, I have both boarding passes on my phone. Good thing we decided to travel light!","translation":"Sí, tengo ambos pases de abordar en mi celular. ¡Qué bueno que decidimos viajar ligero!","highlights":[{"text":"boarding passes","meaningEs":"pases de abordar","nuance":"Documento indispensable en la puerta de embarque."},{"text":"travel light","meaningEs":"viajar ligero de equipaje","nuance":"Ideal para evitar filas de equipaje facturado."}]},{"speaker":"Sofia","text":"Look, gate 14 is right ahead—we made it in the nick of time!","translation":"Mira, la puerta 14 está justo adelante, ¡llegamos justo a tiempo!","highlights":[{"text":"in the nick of time","meaningEs":"justo a tiempo / por los pelos","nuance":"Expresa alivio al llegar en el último segundo."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'home'),
  'sunday-morning-at-home',
  'Domingo en casa recibiendo visitas',
  'A2',
  'DIALOGUE',
  'Preparar la casa rápido antes de recibir a un amigo con phrasal verbs cotidianos.',
  'en',
  '[{"speaker":"Clara","text":"We ran out of coffee and the dishes are still on the countertop!","translation":"¡Nos quedamos sin café y los platos siguen en el mesón de la cocina!","highlights":[{"text":"ran out of","meaningEs":"quedarse sin algo","nuance":"Pasado de run out of."},{"text":"countertop","meaningEs":"mesón / encimera de cocina","nuance":"Superficie principal donde preparas comida."}]},{"speaker":"Lucas","text":"No worries, I will tidy up the living room and put away the laundry basket.","translation":"No te preocupes, yo ordeno la sala y guardo el cesto de ropa sucia.","highlights":[{"text":"tidy up","meaningEs":"ordenar / recoger rápido","nuance":"Muy natural para arreglar un cuarto."},{"text":"put away","meaningEs":"guardar en su sitio","nuance":"Se usa para ropa, platos o compras."}]},{"speaker":"Clara","text":"Hey Alex, come on in and make yourself at home!","translation":"¡Hola Alex, pasa y siéntete como en casa!","highlights":[{"text":"make yourself at home","meaningEs":"siéntete como en casa","nuance":"La bienvenida más natural en inglés."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'dining'),
  'dinner-with-friends',
  'Cenando en un restaurante nuevo',
  'A2',
  'DIALOGUE',
  'Pedir entradas, manejar un retraso del mesero y dividir la cuenta con amigos.',
  'en',
  '[{"speaker":"Maya","text":"I didn''t feel like cooking, so I''m glad we decided to eat out tonight.","translation":"No tenía ganas de cocinar, así que me alegra que decidiéramos comer fuera esta noche.","highlights":[{"text":"eat out","meaningEs":"comer fuera (en restaurante)","nuance":"Lo opuesto es eat in."}]},{"speaker":"Waiter","text":"Sorry for the short wait! Your appetizer is on the house this evening.","translation":"¡Disculpen la breve espera! Su entrada corre por cuenta de la casa esta noche.","highlights":[{"text":"appetizer","meaningEs":"entrada / aperitivo","nuance":"En Reino Unido suelen decir starter."},{"text":"on the house","meaningEs":"invita la casa (gratis)","nuance":"Muy común en restaurantes y cafés."}]},{"speaker":"Daniel","text":"That was delicious. Should we split the bill and ask for a box for the leftovers?","translation":"Estuvo delicioso. ¿Dividimos la cuenta y pedimos una caja para las sobras?","highlights":[{"text":"split the bill","meaningEs":"dividir la cuenta","nuance":"Dividir el total entre todos."},{"text":"leftovers","meaningEs":"sobras de comida","nuance":"Siempre va en plural."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'work'),
  'sprint-kickoff-meeting',
  'Arranque de proyecto en el trabajo',
  'B2',
  'DIALOGUE',
  'Una reunión corta de equipo llena de expresiones laborales reales.',
  'en',
  '[{"speaker":"Elena","text":"Let''s get the ball rolling. Before we start coding, let''s make sure we''re on the same page.","translation":"Pongamos esto en marcha. Antes de empezar a programar, asegurémonos de estar alineados.","highlights":[{"text":"get the ball rolling","meaningEs":"poner en marcha una reunión o proyecto","nuance":"Frase natural para abrir sesiones."},{"text":"on the same page","meaningEs":"estar alineados / entender lo mismo","nuance":"Clave en trabajo en equipo."}]},{"speaker":"Carlos","text":"I''m glad you brought up the deadline. We need to figure out the login bug first.","translation":"Me alegra que hayas sacado el tema de la fecha límite. Primero debemos resolver el bug del login.","highlights":[{"text":"brought up","meaningEs":"sacar un tema / mencionar","nuance":"Pasado de bring up."},{"text":"figure out","meaningEs":"descifrar / resolver","nuance":"Uno de los phrasal verbs más usados en trabajo."}]},{"speaker":"Elena","text":"Great—let''s wrap up here and I''ll follow up with the notes by email.","translation":"Genial, cerremos aquí y hago seguimiento con las notas por correo.","highlights":[{"text":"wrap up","meaningEs":"cerrar / concluir","nuance":"Súper común al terminar llamadas."},{"text":"follow up","meaningEs":"hacer seguimiento","nuance":"Imprescindible en correos laborales."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'casual'),
  'catching-up-at-coffee',
  'Poniéndose al día con un viejo amigo',
  'B1',
  'DIALOGUE',
  'Encuentro casual en un café usando modismos cotidianos entre amigos.',
  'en',
  '[{"speaker":"Liam","text":"You won''t believe who I bumped into yesterday—our old roommate from college!","translation":"¡No vas a creer con quién me topé ayer: nuestro viejo compañero de universidad!","highlights":[{"text":"bumped into","meaningEs":"encontrarse por casualidad","nuance":"Sinónimo muy común: run into."}]},{"speaker":"Nora","text":"No way! It''s been ages. We only hang out once in a blue moon these days.","translation":"¡No puede ser! Hace siglos. Hoy en día solo salimos muy de vez en cuando.","highlights":[{"text":"hang out","meaningEs":"pasar el rato / salir relajado","nuance":"La forma más natural de hablar de juntarse con amigos."},{"text":"once in a blue moon","meaningEs":"muy de vez en cuando / casi nunca","nuance":"Expresión muy colorida para baja frecuencia."}]},{"speaker":"Liam","text":"Let''s not overplan Saturday—we can just play it by ear and catch up properly.","translation":"No sobreplaneemos el sábado; improvisemos sobre la marcha y pongámonos bien al día.","highlights":[{"text":"play it by ear","meaningEs":"improvisar sobre la marcha","nuance":"Ideal para planes flexibles."},{"text":"catch up","meaningEs":"ponerse al día","nuance":"Usado cuando hace tiempo no hablas con alguien."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'emotions'),
  'handling-a-rough-week',
  'Apoyando a un amigo en una semana difícil',
  'B1',
  'DIALOGUE',
  'Expresiones empáticas para hablar de estrés, alivio y ánimo.',
  'en',
  '[{"speaker":"Valeria","text":"I''m feeling a bit under the weather and completely overwhelmed with exams.","translation":"Me siento un poco indispuesta y completamente abrumada con los exámenes.","highlights":[{"text":"under the weather","meaningEs":"sentirse indispuesto / algo enfermo","nuance":"Muy natural para malestar leve."},{"text":"overwhelmed","meaningEs":"abrumado / saturado","nuance":"Describe saturación mental."}]},{"speaker":"Sam","text":"Take a breath and calm down—don''t give up now, you''re almost done!","translation":"Respira y cálmate; no te rindas ahora, ¡ya casi terminas!","highlights":[{"text":"calm down","meaningEs":"calmarse / tranquilizarse","nuance":"Suena más cálido acompañado de empatía."},{"text":"give up","meaningEs":"rendirse","nuance":"También significa dejar un hábito."}]},{"speaker":"Valeria","text":"Thanks, Sam. I''ll just bite the bullet on the last paper and keep my chin up.","translation":"Gracias, Sam. Voy a hacer de tripas corazón con el último ensayo y mantener el ánimo arriba.","highlights":[{"text":"bite the bullet","meaningEs":"hacer de tripas corazón / afrontar algo difícil","nuance":"Usado al encarar algo que venías evitando."},{"text":"keep my chin up","meaningEs":"mantener el ánimo arriba","nuance":"Expresión cálida ante un tropiezo."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'tech'),
  'production-deploy-story',
  'Un despliegue de viernes en producción',
  'B2',
  'STORY',
  'Micro-historia técnica sobre backups, contenedores y soluciones temporales.',
  'en',
  '[{"speaker":"Narrator","text":"Before rolling out the new Android update, the team backed up the production database.","translation":"Antes de desplegar la nueva actualización de Android, el equipo respaldó la base de datos de producción.","highlights":[{"text":"rolling out","meaningEs":"desplegar / lanzar gradualmente","nuance":"Verbo clave en lanzamientos de software."},{"text":"backed up","meaningEs":"hacer copia de seguridad","nuance":"Como sustantivo es backup."}]},{"speaker":"Narrator","text":"Under the hood, a missing index created a bottleneck, so they spun up a test container to reproduce it.","translation":"Por debajo, un índice faltante creó un cuello de botella, así que levantaron un contenedor de prueba para reproducirlo.","highlights":[{"text":"Under the hood","meaningEs":"por debajo / internamente","nuance":"Muy usado para explicar arquitectura."},{"text":"bottleneck","meaningEs":"cuello de botella","nuance":"Punto que frena todo el rendimiento."},{"text":"spun up","meaningEs":"levantar rápidamente (servidor/contenedor)","nuance":"Pasado de spin up."}]},{"speaker":"Narrator","text":"Instead of reinventing the wheel, they shipped a clean fix and called it a day.","translation":"En vez de reinventar la rueda, publicaron una solución limpia y terminaron la jornada.","highlights":[{"text":"reinventing the wheel","meaningEs":"reinventar la rueda","nuance":"Evitar rehacer algo que ya existe."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'health'),
  'back-to-the-gym',
  'Volviendo al gimnasio después de una gripe',
  'B1',
  'DIALOGUE',
  'Hábitos saludables, calentamiento y recuperación física.',
  'en',
  '[{"speaker":"Diego","text":"Glad to see you back on your feet! Are you ready to work out again?","translation":"¡Qué bueno verte recuperado! ¿Listo para volver a entrenar?","highlights":[{"text":"back on your feet","meaningEs":"recuperado / de vuelta a la normalidad","nuance":"Sirve para salud y recuperación general."},{"text":"work out","meaningEs":"hacer ejercicio / entrenar","nuance":"Como sustantivo es workout."}]},{"speaker":"Paula","text":"Yes! I''ll warm up slowly today and cut down on late-night coffee this month.","translation":"¡Sí! Hoy calentaré despacio y voy a reducir el café nocturno este mes.","highlights":[{"text":"warm up","meaningEs":"calentar antes de entrenar","nuance":"Lo opuesto es cool down."},{"text":"cut down on","meaningEs":"reducir el consumo de","nuance":"Ideal para hábitos de salud."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'money'),
  'planning-a-budget-trip',
  'Ahorrando juntos para un viaje',
  'B1',
  'DIALOGUE',
  'Cómo hablar de presupuestos, ahorros y compartir gastos en inglés natural.',
  'en',
  '[{"speaker":"Andres","text":"We''re traveling on a tight budget, so let''s cut back on random delivery orders.","translation":"Vamos a viajar con un presupuesto ajustado, así que recortemos los domicilios impulsivos.","highlights":[{"text":"on a tight budget","meaningEs":"con presupuesto ajustado","nuance":"Muy común al planear viajes."},{"text":"cut back on","meaningEs":"recortar gastos en","nuance":"Usado para reducir gastos recurrentes."}]},{"speaker":"Laura","text":"Agreed! I''ve been saving up since January and everyone can chip in for the rental car.","translation":"¡De acuerdo! Llevo ahorrando desde enero y todos podemos poner una parte para el carro alquilado.","highlights":[{"text":"saving up","meaningEs":"ahorrar para una meta concreta","nuance":"Implica un objetivo específico."},{"text":"chip in","meaningEs":"poner una parte / hacer vaca","nuance":"Equivalente coloquial a cooperar entre varios."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'study'),
  'preparing-for-finals',
  'Preparándose para un examen de idiomas',
  'B1',
  'STORY',
  'Micro-historia sobre constancia, repaso y aprobar con honores.',
  'en',
  '[{"speaker":"Narrator","text":"Two weeks before her certification, Camila decided to brush up on phrasal verbs and hit the books every evening.","translation":"Dos semanas antes de su certificación, Camila decidió refrescar phrasal verbs y ponerse a estudiar en serio cada noche.","highlights":[{"text":"brush up on","meaningEs":"repasar / refrescar conocimientos","nuance":"Ideal para idiomas."},{"text":"hit the books","meaningEs":"ponerse a estudiar en serio","nuance":"Expresión clásica de estudiantes."}]},{"speaker":"Narrator","text":"She never fell behind on her reviews and passed the exam with flying colors.","translation":"Nunca se atrasó en sus repasos y aprobó el examen con notas sobresalientes.","highlights":[{"text":"fell behind","meaningEs":"quedarse atrasado","nuance":"Pasado de fall behind."},{"text":"with flying colors","meaningEs":"con honores / gran éxito","nuance":"Siempre va junto a pass."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'city'),
  'navigating-rush-hour',
  'Evitando la hora pico en la ciudad',
  'A2',
  'DIALOGUE',
  'Direcciones, atajos y transporte urbano en conversación real.',
  'en',
  '[{"speaker":"Driver","text":"Traffic is bumper-to-bumper during rush hour, so let''s take a shortcut.","translation":"El tráfico está súper trancado en hora pico, así que tomemos un atajo.","highlights":[{"text":"bumper-to-bumper","meaningEs":"tráfico totalmente trancado","nuance":"Literalmente parachoques con parachoques."},{"text":"rush hour","meaningEs":"hora pico","nuance":"Horas de mayor congestión."},{"text":"shortcut","meaningEs":"atajo","nuance":"Camino más corto."}]},{"speaker":"Passenger","text":"Perfect! You can pull over right around the corner by the crosswalk.","translation":"¡Perfecto! Puedes orillarte justo a la vuelta de la esquina junto a la cebra.","highlights":[{"text":"pull over","meaningEs":"orillarse y detener el carro","nuance":"Muy útil en taxis o viajes."},{"text":"right around the corner","meaningEs":"a la vuelta de la esquina","nuance":"Significa muy cerca."}]}]'
),
(
  (SELECT id FROM learning_situation WHERE slug = 'entertainment'),
  'weekend-series-recommendation',
  'Recomendando una serie para el fin de semana',
  'A2',
  'DIALOGUE',
  'Hablar de estrenos, giros de trama y relajarse después del trabajo.',
  'en',
  '[{"speaker":"Leo","text":"That new mystery series comes out tonight—I''m definitely going to binge-watch it to wind down.","translation":"Esa nueva serie de misterio se estrena hoy; definitivamente la voy a maratonear para desconectarme.","highlights":[{"text":"comes out","meaningEs":"estrenarse / salir al público","nuance":"Usado para series, películas y álbumes."},{"text":"binge-watch","meaningEs":"maratonear una serie","nuance":"Ver varios episodios seguidos."},{"text":"wind down","meaningEs":"relajarse / desconectarse","nuance":"Ideal al final del día."}]},{"speaker":"Mia","text":"No spoilers! The trailer kept me on the edge of my seat and the soundtrack is amazing.","translation":"¡Sin spoilers! El tráiler me tuvo en suspenso total y la banda sonora es increíble.","highlights":[{"text":"on the edge of my seat","meaningEs":"en suspenso total","nuance":"Muy usada para thrillers y deportes."},{"text":"soundtrack","meaningEs":"banda sonora","nuance":"Música oficial de una película o serie."}]}]'
)
ON CONFLICT (slug) DO NOTHING;

-- Seed 6 short intentional challenges
INSERT INTO learning_challenge (situation_id, slug, title, description, challenge_type, target_count, icon, sort_order) VALUES
((SELECT id FROM learning_situation WHERE slug = 'travel'), 'master-travel-pack', 'Listo para viajar', 'Guarda 5 expresiones de viajes o completa la escena del aeropuerto.', 'SAVE_FROM_SITUATION', 5, 'plane', 1),
((SELECT id FROM learning_situation WHERE slug = 'work'), 'ace-work-english', 'Inglés para el trabajo', 'Guarda 5 expresiones laborales o practica un roleplay de entrevista.', 'SAVE_FROM_SITUATION', 5, 'briefcase', 2),
((SELECT id FROM learning_situation WHERE slug = 'home'), 'everyday-home-phrases', 'Natural en casa', 'Guarda 5 expresiones cotidianas del hogar en tu Bóveda.', 'SAVE_FROM_SITUATION', 5, 'home', 3),
(NULL, 'complete-3-scenes', 'Lector en contexto', 'Completa 3 mini-escenas interactivas escuchando y explorando expresiones.', 'COMPLETE_SCENE', 3, 'book-open', 4),
(NULL, 'roleplay-explorer', 'Primera conversación real', 'Envía 5 mensajes en escenarios de Roleplay con IA.', 'ROLEPLAY_TURN', 5, 'message-circle', 5),
(NULL, 'speaking-practice-5', 'Entrena tu pronunciación', 'Completa 5 ejercicios de pronunciación o escucha en Práctica.', 'PRACTICE_REVIEWS', 5, 'mic', 6)
ON CONFLICT (slug) DO NOTHING;
