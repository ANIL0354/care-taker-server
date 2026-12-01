INSERT INTO hospitals (name, address, city)
VALUES
    ('Postgraduate Institute of Medical Education and Research (PGIMER)', 'Sector 12', 'Chandigarh'),
    ('Government Medical College and Hospital (GMCH)', 'Sector 32', 'Chandigarh'),
    ('Government Multi-Speciality Hospital (GMSH)', 'Sector 16', 'Chandigarh'),
    ('Fortis Hospital Mohali', 'Sector 62, Phase VIII', 'Mohali'),
    ('Max Super Speciality Hospital Mohali', 'Civil Hospital Complex, Phase VI', 'Mohali'),
    ('Ivy Hospital Mohali', 'Sector 71', 'Mohali'),
    ('Civil Hospital Mohali', 'Phase VI', 'Mohali'),
    ('Park Hospital Mohali', 'Sector H, Phase 1', 'Mohali'),
    ('Alchemist Hospital Panchkula', 'Sector 21', 'Panchkula'),
    ('Paras Hospital Panchkula', 'Sector 22', 'Panchkula'),
    ('Civil Hospital Panchkula', 'Sector 6', 'Panchkula'),
    ('Ojas Hospital Panchkula', 'Sector 26', 'Panchkula');

SELECT setval(pg_get_serial_sequence('hospitals', 'id'), (SELECT MAX(id) FROM hospitals));
